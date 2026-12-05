package pl.madzierski.daniel.transaction;

import lombok.AllArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.product_dict.ProductDictFacade;
import pl.madzierski.daniel.receipt.ReceiptFacade;
import pl.madzierski.daniel.receipt.model.ReceiptItemAmount;
import pl.madzierski.daniel.transaction.model.*;
import pl.madzierski.daniel.user.model.AuthenticatedUser;
import pl.madzierski.daniel.wallet.WalletFacade;
import pl.madzierski.daniel.wallet.WalletQueryRepository;
import pl.madzierski.daniel.wallet.model.WalletQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@AllArgsConstructor
public class TransactionFacade {

    private final BankTransactionRepository transactionRepository;
    private final TransactionQueryRepository transactionQueryRepository;
    private final List<BankStatementParser> parsers;
    private final WalletFacade walletFacade;
    private final WalletQueryRepository walletQueryRepository;
    private final ReceiptFacade receiptFacade;
    private final ProductDictFacade productDictFacade;
    private final List<TransactionUsage> transactionUsages;

    @Transactional
    ImportTransactionsResponse importTransactions(AuthenticatedUser user, UUID walletId, byte[] content, BankStatementFormat format) {
        if (!walletFacade.isWalletAccessible(user, walletId))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
        List<BankTransactionData> parsed = parser(format).parse(content);
        List<String> importKeys = TransactionImportKeys.of(parsed);
        Set<String> existing = transactionRepository.findExistingImportKeys(walletId, importKeys);
        int imported = 0;
        BigDecimal balanceChange = BigDecimal.ZERO;
        for (int i = 0; i < parsed.size(); i++) {
            if (existing.contains(importKeys.get(i))) continue;
            BankTransaction transaction = BankTransaction.create(parsed.get(i), importKeys.get(i), new WalletQuery(walletId), user.toUserQuery());
            transactionRepository.save(transaction);
            balanceChange = balanceChange.add(transaction.getAmount());
            imported++;
        }
        if (imported > 0) walletFacade.changeBalance(walletId, balanceChange);
        return new ImportTransactionsResponse(imported, parsed.size() - imported);
    }

    GetBankStatementFormatsResponse getFormats() {
        return new GetBankStatementFormatsResponse(parsers.stream().map(BankStatementParser::format).sorted().toList());
    }

    GetWalletTransactionsResponse getWalletTransactions(AuthenticatedUser user, UUID walletId, YearMonth month) {
        walletQueryRepository.getWalletDetails(walletId, user.id())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.WALLET_NOT_FOUND));
        Collection<BankTransactionDto> transactions = transactionQueryRepository.findAllByWallet(walletId, user.id(),
            month.atDay(1), month.plusMonths(1).atDay(1));
        Map<UUID, String> receiptNames = receiptFacade.findReceiptNames(user,
            transactions.stream().map(BankTransactionDto::receiptId).filter(Objects::nonNull).toList());
        return new GetWalletTransactionsResponse(transactions, receiptNames, receiptCategoryAmounts(user, transactions));
    }

    @Transactional
    UpdateTransactionResponse updateCategory(AuthenticatedUser user, UUID transactionId, UpdateTransactionCategoryRequest request) {
        BankTransaction transaction = findAccessible(user, transactionId);
        ensureVersion(transaction.getVersion(), request.version());
        if (transaction.getReceiptId() != null)
            throw new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_CATEGORY_FROM_RECEIPT);
        if (request.categoryId() != null && !productDictFacade.categoryExists(request.categoryId()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.PRODUCT_CATEGORY_NOT_FOUND);
        transaction.changeCategory(request.categoryId());
        return new UpdateTransactionResponse(transactionRepository.save(transaction).getId());
    }

    @Transactional
    UpdateTransactionResponse attachReceipt(AuthenticatedUser user, UUID transactionId, AttachReceiptRequest request) {
        BankTransaction transaction = findAccessible(user, transactionId);
        ensureVersion(transaction.getVersion(), request.version());
        if (request.receiptId().equals(transaction.getReceiptId())) return new UpdateTransactionResponse(transaction.getId());
        if (!receiptFacade.isReceiptInWallet(user, request.receiptId(), transaction.getWallet().id()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.RECEIPT_NOT_FOUND);
        if (transactionRepository.isReceiptAttached(request.receiptId()))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.RECEIPT_ALREADY_ATTACHED);
        transaction.attachReceipt(request.receiptId());
        return new UpdateTransactionResponse(transactionRepository.save(transaction).getId());
    }

    @Transactional
    UpdateTransactionResponse detachReceipt(AuthenticatedUser user, UUID transactionId, Long version) {
        BankTransaction transaction = findAccessible(user, transactionId);
        ensureVersion(transaction.getVersion(), version);
        transaction.detachReceipt();
        return new UpdateTransactionResponse(transactionRepository.save(transaction).getId());
    }

    @Transactional
    void deleteTransaction(AuthenticatedUser user, UUID transactionId) {
        BankTransaction transaction = findAccessible(user, transactionId);
        if (transactionUsages.stream().anyMatch(usage -> usage.isTransactionUsed(transactionId)))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_HAS_DEBTS);
        transactionRepository.deleteById(transactionId);
        walletFacade.changeBalance(transaction.getWallet().id(), transaction.getAmount().negate());
    }

    @Transactional(readOnly = true)
    public Optional<BigDecimal> findExpenseAmount(AuthenticatedUser user, UUID transactionId) {
        return transactionRepository.findAccessible(transactionId, user.toUserQuery())
            .map(BankTransaction::getAmount)
            .filter(amount -> amount.signum() < 0)
            .map(BigDecimal::negate);
    }

    public List<BankTransactionDto> findTransactions(AuthenticatedUser user, Collection<UUID> transactionIds) {
        if (transactionIds.isEmpty()) return List.of();
        return transactionQueryRepository.findAllByIds(transactionIds, user.id());
    }

    public List<CategorySpendingDto> findCategorySpending(AuthenticatedUser user, Collection<UUID> walletIds, LocalDate from, LocalDate to) {
        if (walletIds.isEmpty()) return List.of();
        List<BankTransactionDto> expenses = transactionQueryRepository.findAllByWallets(walletIds, user.id(), from, to).stream()
            .filter(transaction -> transaction.amount().signum() < 0)
            .toList();
        Map<UUID, List<ReceiptItemAmount>> items = receiptFacade.findPreferredItemAmounts(user,
            expenses.stream().map(BankTransactionDto::receiptId).filter(Objects::nonNull).toList());
        Map<UUID, UUID> categoryIds = productDictFacade.findCategoryIdsByProductIds(items.values().stream()
            .flatMap(List::stream).map(ReceiptItemAmount::productId).filter(Objects::nonNull).collect(Collectors.toSet()));
        List<CategorySpendingDto> spending = new ArrayList<>();
        expenses.forEach(transaction -> {
            List<ReceiptItemAmount> pricedItems = transaction.receiptId() == null ? List.of()
                : items.getOrDefault(transaction.receiptId(), List.of()).stream().filter(item -> item.totalPrice() != null).toList();
            if (pricedItems.isEmpty()) {
                spending.add(new CategorySpendingDto(transaction.categoryId(), transaction.amount().negate(), transaction.id(),
                    transaction.transactionDate(), counterparty(transaction), transaction.description(), false, null, null));
                return;
            }
            pricedItems
                .forEach(item -> spending.add(new CategorySpendingDto(item.productId() == null ? null : categoryIds.get(item.productId()),
                    item.totalPrice(), transaction.id(), transaction.transactionDate(), counterparty(transaction), transaction.description(),
                    true, item.productId(), item.name())));
        });
        return spending;
    }

    private static String counterparty(BankTransactionDto transaction) {
        return transaction.recipientName() != null && !transaction.recipientName().isBlank()
            ? transaction.recipientName() : transaction.senderName();
    }

    private Map<UUID, Map<UUID, BigDecimal>> receiptCategoryAmounts(AuthenticatedUser user, Collection<BankTransactionDto> transactions) {
        List<UUID> receiptIds = transactions.stream().map(BankTransactionDto::receiptId).filter(Objects::nonNull).toList();
        Map<UUID, List<ReceiptItemAmount>> items = receiptFacade.findPreferredItemAmounts(user, receiptIds);
        Map<UUID, UUID> categoryIds = productDictFacade.findCategoryIdsByProductIds(items.values().stream()
            .flatMap(List::stream).map(ReceiptItemAmount::productId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<UUID, Map<UUID, BigDecimal>> result = new HashMap<>();
        items.forEach((receiptId, receiptItems) -> {
            Map<UUID, BigDecimal> amounts = new HashMap<>();
            receiptItems.stream()
                .filter(item -> item.totalPrice() != null)
                .forEach(item -> amounts.merge(item.productId() == null ? null : categoryIds.get(item.productId()), item.totalPrice(), BigDecimal::add));
            result.put(receiptId, amounts);
        });
        return result;
    }

    private BankTransaction findAccessible(AuthenticatedUser user, UUID transactionId) {
        return transactionRepository.findAccessible(transactionId, user.toUserQuery())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_NOT_FOUND));
    }

    private BankStatementParser parser(BankStatementFormat format) {
        return parsers.stream()
            .filter(parser -> parser.format() == format)
            .findFirst()
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_FORMAT_NOT_SUPPORTED));
    }

    private static void ensureVersion(Long current, Long expected) {
        if (!Objects.equals(current, expected)) throw new AppRuntimeException(AppRuntimeExceptionMessages.VERSION_CONFLICT);
    }
}
