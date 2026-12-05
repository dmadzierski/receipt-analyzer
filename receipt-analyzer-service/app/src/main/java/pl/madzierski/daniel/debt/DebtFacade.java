package pl.madzierski.daniel.debt;

import lombok.AllArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import pl.madzierski.daniel.debt.model.*;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.product_dict.ProductDictFacade;
import pl.madzierski.daniel.transaction.TransactionFacade;
import pl.madzierski.daniel.transaction.model.BankTransactionDto;
import pl.madzierski.daniel.transaction.model.CategorySpendingDto;
import pl.madzierski.daniel.transaction.model.TransactionSummaryDto;
import pl.madzierski.daniel.user.model.AuthenticatedUser;
import pl.madzierski.daniel.wallet.WalletFacade;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@AllArgsConstructor
public class DebtFacade {

    private final PersonRepository personRepository;
    private final DebtRepository debtRepository;
    private final RepaymentRepository repaymentRepository;
    private final PersonQueryRepository personQueryRepository;
    private final DebtQueryRepository debtQueryRepository;
    private final RepaymentQueryRepository repaymentQueryRepository;
    private final TransactionFacade transactionFacade;
    private final WalletFacade walletFacade;
    private final ProductDictFacade productDictFacade;

    @Transactional
    CreatePersonResponse createPerson(AuthenticatedUser user, CreatePersonRequest request) {
        if (personRepository.existsByName(request.name().trim(), user.toUserQuery()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.PERSON_ALREADY_EXISTS);
        return new CreatePersonResponse(personRepository.save(Person.create(request.name(), user.toUserQuery())).getId());
    }

    GetPersonListResponse getPersons(AuthenticatedUser user) {
        return new GetPersonListResponse(personQueryRepository.findAllByOwner(user.id()));
    }

    @Transactional
    void deletePerson(AuthenticatedUser user, UUID personId) {
        personRepository.findAccessible(personId, user.toUserQuery())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.PERSON_NOT_FOUND));
        if (debtRepository.existsByPersonId(personId) || repaymentRepository.existsByPersonId(personId))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.PERSON_IN_USE);
        personRepository.deleteById(personId);
    }

    @Transactional
    CreateDebtsResponse createDebts(AuthenticatedUser user, CreateDebtsRequest request) {
        TransactionSummaryDto expense = findExpense(user, request.transactionId());
        List<UUID> personIds = request.debts().stream().map(CreateDebtsRequest.NewDebt::personId).distinct().toList();
        if (!personRepository.allAccessible(personIds, user.toUserQuery()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.PERSON_NOT_FOUND);
        BigDecimal requested = request.debts().stream().map(CreateDebtsRequest.NewDebt::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        ensureFitInExpense(debtRepository.sumAmountByTransactionId(request.transactionId()).add(requested), expense);
        return new CreateDebtsResponse(request.debts().stream()
            .map(debt -> debtRepository.save(Debt.create(debt.personId(), request.transactionId(), expense.walletId(), debt.amount(),
                user.toUserQuery())))
            .map(Debt::getId)
            .toList());
    }

    @Transactional
    UpdateDebtResponse updateDebt(AuthenticatedUser user, UUID debtId, UpdateDebtRequest request) {
        Debt debt = findAccessible(user, debtId);
        if (!Objects.equals(debt.getVersion(), request.version()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.VERSION_CONFLICT);
        BigDecimal returned = repaymentRepository.sumAllocatedByDebtIds(List.of(debtId)).getOrDefault(debtId, BigDecimal.ZERO);
        if (!debt.canChangeAmountTo(request.amount(), returned))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_BELOW_RETURNED);
        TransactionSummaryDto expense = findExpense(user, debt.getTransactionId());
        BigDecimal others = debtRepository.sumAmountByTransactionId(debt.getTransactionId()).subtract(debt.getAmount());
        ensureFitInExpense(others.add(request.amount()), expense);
        debt.changeAmount(request.amount(), returned);
        return new UpdateDebtResponse(debtRepository.save(debt).getId());
    }

    @Transactional
    void deleteDebt(AuthenticatedUser user, UUID debtId) {
        findAccessible(user, debtId);
        if (repaymentRepository.existsByDebtId(debtId)) throw new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_HAS_REPAYMENTS);
        debtRepository.deleteById(debtId);
    }

    @Transactional
    CreateRepaymentResponse createRepayment(AuthenticatedUser user, CreateRepaymentRequest request) {
        if (!walletFacade.isWalletAccessible(user, request.walletId()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
        personRepository.findAccessible(request.personId(), user.toUserQuery())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.PERSON_NOT_FOUND));
        ensureKindDetails(user, request);
        List<RepaymentAllocation> allocations = DebtMapper.toAllocations(request);
        ensureAllocations(user, request, allocations);
        Repayment repayment = repaymentRepository.save(Repayment.create(request.walletId(), request.personId(), request.date(),
            request.amount(), request.kind(), request.description(), request.categoryId(), request.transactionId(), allocations,
            user.toUserQuery()));
        changeBalance(repayment.getWalletId(), repayment.walletBalanceChange());
        return new CreateRepaymentResponse(repayment.getId());
    }

    @Transactional
    void deleteRepayment(AuthenticatedUser user, UUID repaymentId) {
        Repayment repayment = repaymentRepository.findAccessible(repaymentId, user.toUserQuery())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.REPAYMENT_NOT_FOUND));
        repaymentRepository.deleteById(repaymentId);
        changeBalance(repayment.getWalletId(), repayment.walletBalanceChange().negate());
    }

    GetDebtListResponse getDebts(AuthenticatedUser user, Collection<UUID> walletIds) {
        List<DebtDto> debts = walletIds.isEmpty() ? List.of() : debtQueryRepository.findAllByWallets(walletIds, user.id());
        List<RepaymentDto> repayments = walletIds.isEmpty() ? List.of() : repaymentQueryRepository.findAllByWallets(walletIds, user.id());
        Map<UUID, BankTransactionDto> transactions = transactionFacade
            .findTransactions(user, debts.stream().map(DebtDto::transactionId).distinct().toList()).stream()
            .collect(Collectors.toMap(BankTransactionDto::id, Function.identity()));
        return new GetDebtListResponse(personQueryRepository.findAllByOwner(user.id()), debts, repayments, transactions);
    }

    GetIncomingTransactionsResponse getIncomingTransactions(AuthenticatedUser user, UUID walletId) {
        if (!walletFacade.isWalletAccessible(user, walletId)) throw new AppRuntimeException(AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
        Set<UUID> linked = repaymentQueryRepository.findLinkedTransactionIds(walletId, user.id());
        return new GetIncomingTransactionsResponse(transactionFacade
            .findIncomingTransactions(user, walletId).stream()
            .filter(transaction -> !linked.contains(transaction.id()))
            .toList());
    }

    public Map<UUID, BigDecimal> findDebtTotalsByTransactionIds(AuthenticatedUser user, Collection<UUID> transactionIds) {
        if (transactionIds.isEmpty()) return Map.of();
        return debtQueryRepository.findAllByTransactionIds(transactionIds, user.id()).stream()
            .collect(Collectors.toMap(DebtDto::transactionId, DebtDto::amount, BigDecimal::add));
    }

    public List<CategorySpendingDto> findPurchaseRepayments(AuthenticatedUser user, Collection<UUID> walletIds, LocalDate from,
                                                            LocalDate to) {
        if (walletIds.isEmpty()) return List.of();
        Map<UUID, String> names = personQueryRepository.findAllByOwner(user.id()).stream()
            .collect(Collectors.toMap(PersonDto::id, PersonDto::name));
        return repaymentQueryRepository.findPurchasesInPeriod(walletIds, user.id(), from, to).stream()
            .map(repayment -> new CategorySpendingDto(repayment.categoryId(), repayment.amount(), repayment.id(), repayment.date(),
                names.get(repayment.personId()), repayment.description(), false, null, null))
            .toList();
    }

    private void ensureKindDetails(AuthenticatedUser user, CreateRepaymentRequest request) {
        if (!request.kind().accepts(request.categoryId(), request.transactionId()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.REPAYMENT_INVALID);
        if (request.categoryId() != null && !productDictFacade.categoryExists(request.categoryId()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.PRODUCT_CATEGORY_NOT_FOUND);
        if (request.transactionId() == null) return;
        TransactionSummaryDto incoming = transactionFacade.findTransactionSummary(user, request.transactionId())
            .filter(transaction -> transaction.walletId().equals(request.walletId()) && transaction.amount().signum() > 0
                && !transaction.transfer() && request.amount().compareTo(transaction.amount()) <= 0)
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.REPAYMENT_TRANSACTION_INVALID));
        if (repaymentRepository.existsByTransactionId(incoming.id()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.REPAYMENT_TRANSACTION_INVALID);
    }

    private void ensureAllocations(AuthenticatedUser user, CreateRepaymentRequest request, List<RepaymentAllocation> allocations) {
        if (!Repayment.hasDistinctDebts(allocations)) throw new AppRuntimeException(AppRuntimeExceptionMessages.REPAYMENT_INVALID);
        List<UUID> debtIds = allocations.stream().map(RepaymentAllocation::debtId).toList();
        Map<UUID, Debt> debts = debtRepository.findAllAccessible(debtIds, user.toUserQuery()).stream()
            .filter(debt -> debt.belongsTo(request.personId(), request.walletId()))
            .collect(Collectors.toMap(Debt::getId, Function.identity()));
        if (debts.size() != debtIds.size()) throw new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_NOT_FOUND);
        Map<UUID, BigDecimal> returned = repaymentRepository.sumAllocatedByDebtIds(debtIds);
        if (allocations.stream().anyMatch(allocation -> !debts.get(allocation.debtId())
            .canTake(allocation.amount(), returned.getOrDefault(allocation.debtId(), BigDecimal.ZERO))))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.REPAYMENT_EXCEEDS_DEBT);
        if (!Repayment.allocationsAddUpTo(request.amount(), allocations))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.REPAYMENT_ALLOCATION_MISMATCH);
    }

    private void changeBalance(UUID walletId, BigDecimal change) {
        if (change.signum() != 0) walletFacade.changeBalance(walletId, change);
    }

    private TransactionSummaryDto findExpense(AuthenticatedUser user, UUID transactionId) {
        return transactionFacade.findTransactionSummary(user, transactionId)
            .filter(transaction -> transaction.amount().signum() < 0 && !transaction.transfer())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_NOT_FOUND));
    }

    private Debt findAccessible(AuthenticatedUser user, UUID debtId) {
        return debtRepository.findAccessible(debtId, user.toUserQuery())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_NOT_FOUND));
    }

    private static void ensureFitInExpense(BigDecimal debts, TransactionSummaryDto expense) {
        if (!Debt.fitInExpense(debts, expense.amount()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_EXCEEDS_TRANSACTION);
    }
}
