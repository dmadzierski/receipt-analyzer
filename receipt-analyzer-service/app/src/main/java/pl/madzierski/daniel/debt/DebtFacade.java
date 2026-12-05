package pl.madzierski.daniel.debt;

import lombok.AllArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import pl.madzierski.daniel.debt.model.*;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.transaction.TransactionFacade;
import pl.madzierski.daniel.transaction.model.BankTransactionDto;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@AllArgsConstructor
public class DebtFacade {

    private final PersonRepository personRepository;
    private final DebtRepository debtRepository;
    private final PersonQueryRepository personQueryRepository;
    private final DebtQueryRepository debtQueryRepository;
    private final TransactionFacade transactionFacade;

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
        if (debtRepository.existsByPersonId(personId))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.PERSON_IN_USE);
        personRepository.deleteById(personId);
    }

    @Transactional
    CreateDebtsResponse createDebts(AuthenticatedUser user, CreateDebtsRequest request) {
        BigDecimal expense = transactionFacade.findExpenseAmount(user, request.transactionId())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_NOT_FOUND));
        List<UUID> personIds = request.debts().stream().map(CreateDebtsRequest.NewDebt::personId).distinct().toList();
        if (!personRepository.allAccessible(personIds, user.toUserQuery()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.PERSON_NOT_FOUND);
        BigDecimal requested = request.debts().stream().map(CreateDebtsRequest.NewDebt::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        ensureWithinExpense(debtRepository.sumAmountByTransactionId(request.transactionId()).add(requested), expense);
        return new CreateDebtsResponse(request.debts().stream()
            .map(debt -> debtRepository.save(Debt.create(debt.personId(), request.transactionId(), debt.amount(), user.toUserQuery())))
            .map(Debt::getId)
            .toList());
    }

    @Transactional
    UpdateDebtResponse updateDebt(AuthenticatedUser user, UUID debtId, UpdateDebtRequest request) {
        Debt debt = findAccessible(user, debtId);
        if (!Objects.equals(debt.getVersion(), request.version()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.VERSION_CONFLICT);
        if (request.returnedAmount().compareTo(request.amount()) > 0)
            throw new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_RETURNED_TOO_HIGH);
        BigDecimal expense = transactionFacade.findExpenseAmount(user, debt.getTransactionId())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_NOT_FOUND));
        BigDecimal others = debtRepository.sumAmountByTransactionId(debt.getTransactionId()).subtract(debt.getAmount());
        ensureWithinExpense(others.add(request.amount()), expense);
        debt.change(request.amount(), request.returnedAmount());
        return new UpdateDebtResponse(debtRepository.save(debt).getId());
    }

    @Transactional
    void deleteDebt(AuthenticatedUser user, UUID debtId) {
        findAccessible(user, debtId);
        debtRepository.deleteById(debtId);
    }

    GetDebtListResponse getDebts(AuthenticatedUser user) {
        List<DebtDto> debts = debtQueryRepository.findAllByOwner(user.id());
        Map<UUID, BankTransactionDto> transactions = transactionFacade
            .findTransactions(user, debts.stream().map(DebtDto::transactionId).distinct().toList()).stream()
            .collect(Collectors.toMap(BankTransactionDto::id, Function.identity()));
        return new GetDebtListResponse(personQueryRepository.findAllByOwner(user.id()), debts, transactions);
    }

    public Map<UUID, BigDecimal> findDebtTotalsByTransactionIds(AuthenticatedUser user, Collection<UUID> transactionIds) {
        if (transactionIds.isEmpty()) return Map.of();
        return debtQueryRepository.findAllByTransactionIds(transactionIds, user.id()).stream()
            .collect(Collectors.toMap(DebtDto::transactionId, DebtDto::amount, BigDecimal::add));
    }

    private Debt findAccessible(AuthenticatedUser user, UUID debtId) {
        return debtRepository.findAccessible(debtId, user.toUserQuery())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_NOT_FOUND));
    }

    private static void ensureWithinExpense(BigDecimal debts, BigDecimal expense) {
        if (debts.compareTo(expense) > 0) throw new AppRuntimeException(AppRuntimeExceptionMessages.DEBT_EXCEEDS_TRANSACTION);
    }
}
