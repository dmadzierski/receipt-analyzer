package pl.madzierski.daniel.transaction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.transaction.model.AttachReceiptRequest;
import pl.madzierski.daniel.transaction.model.BankStatementFormat;
import pl.madzierski.daniel.transaction.model.GetWalletTransactionsResponse;
import pl.madzierski.daniel.transaction.model.ImportTransactionsResponse;
import pl.madzierski.daniel.transaction.model.MarkTransferRequest;
import pl.madzierski.daniel.transaction.model.UpdateTransactionCategoryRequest;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TransactionFacadeIT extends IntegrationTest {

    private static final String SAMPLE = "transactions/alior_history_sample.csv";

    @Autowired
    private TransactionFacade transactionFacade;

    private AuthenticatedUser user;
    private UUID walletId;

    @BeforeEach
    void createOwnerAndWallet() {
        UUID userId = createUser("transactions-user");
        user = new AuthenticatedUser(userId);
        walletId = createWallet(userId, "Konto");
    }

    @Test
    void listsSupportedBankFormats() {
        assertThat(transactionFacade.getFormats().formats()).containsExactly(BankStatementFormat.ALIOR_CSV);
    }

    @Test
    void importsAllRowsIncludingIdenticalOnes() {
        ImportTransactionsResponse response = importSample();
        flush();

        assertThat(response).isEqualTo(new ImportTransactionsResponse(6, 0));
        List<GetWalletTransactionsResponse.Transaction> transactions = transactions();
        assertThat(transactions).hasSize(6);
        assertThat(transactions.getFirst().transactionDate()).isEqualTo(LocalDate.of(2026, 11, 26));
    }

    @Test
    void listsTransactionsOfOneMonth() {
        importSample();
        flush();

        assertThat(transactionFacade.getWalletTransactions(user, walletId, YearMonth.of(2026, 10)).transactions()).isEmpty();
        assertThat(transactionFacade.getWalletTransactions(user, walletId, YearMonth.of(2026, 11)).transactions()).hasSize(6);
    }

    @Test
    void reimportSkipsTransactionsAlreadyInWallet() {
        importSample();
        flush();

        ImportTransactionsResponse response = importSample();

        assertThat(response).isEqualTo(new ImportTransactionsResponse(0, 6));
        assertThat(count("SELECT COUNT(*) FROM bank_transaction WHERE wallet_id = ?", walletId)).isEqualTo(6);
    }

    @Test
    void sameFileCanBeImportedToAnotherWallet() {
        importSample();
        UUID otherWalletId = createWallet(user.id(), "Inne konto");

        ImportTransactionsResponse response = transactionFacade.importTransactions(user, otherWalletId, readResource(SAMPLE),
            BankStatementFormat.ALIOR_CSV);

        assertThat(response.imported()).isEqualTo(6);
    }

    @Test
    void cannotImportIntoSomeoneElsesWallet() {
        UUID strangerWallet = createWallet(createUser("stranger"), "Cudzy");

        assertError(() -> transactionFacade.importTransactions(user, strangerWallet, readResource(SAMPLE), BankStatementFormat.ALIOR_CSV),
            AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
    }

    @Test
    void rejectsInvalidFile() {
        assertError(() -> transactionFacade.importTransactions(user, walletId, "nie,csv".getBytes(), BankStatementFormat.ALIOR_CSV),
            AppRuntimeExceptionMessages.TRANSACTION_FILE_INVALID);
    }

    @Test
    void attachesReceiptFromTheSameWallet() {
        UUID transactionId = firstTransactionId();
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");

        transactionFacade.attachReceipt(user, transactionId, new AttachReceiptRequest(receiptId, version("bank_transaction", transactionId)));
        flush();

        assertThat(transactions()).filteredOn(transaction -> transaction.id().equals(transactionId))
            .singleElement()
            .satisfies(transaction -> {
                assertThat(transaction.receiptId()).isEqualTo(receiptId);
                assertThat(transaction.receiptName()).isEqualTo("Biedronka");
            });
    }

    @Test
    void cannotAttachReceiptFromAnotherWallet() {
        UUID transactionId = firstTransactionId();
        UUID receiptId = insertReceipt(createWallet(user.id(), "Inne"), null, "Lidl");

        assertError(() -> transactionFacade.attachReceipt(user, transactionId,
            new AttachReceiptRequest(receiptId, version("bank_transaction", transactionId))), AppRuntimeExceptionMessages.RECEIPT_NOT_FOUND);
    }

    @Test
    void cannotAttachReceiptAttachedToAnotherTransaction() {
        importSample();
        flush();
        List<UUID> ids = jdbcTemplate.queryForList("SELECT id FROM bank_transaction WHERE wallet_id = ? ORDER BY transaction_date",
            UUID.class, walletId);
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");
        transactionFacade.attachReceipt(user, ids.get(0), new AttachReceiptRequest(receiptId, version("bank_transaction", ids.get(0))));
        flush();

        assertError(() -> transactionFacade.attachReceipt(user, ids.get(1),
            new AttachReceiptRequest(receiptId, version("bank_transaction", ids.get(1)))), AppRuntimeExceptionMessages.RECEIPT_ALREADY_ATTACHED);
    }

    @Test
    void attachingWithStaleVersionIsRejected() {
        UUID transactionId = firstTransactionId();
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");

        assertError(() -> transactionFacade.attachReceipt(user, transactionId, new AttachReceiptRequest(receiptId, 99L)),
            AppRuntimeExceptionMessages.VERSION_CONFLICT);
    }

    @Test
    void detachesReceipt() {
        UUID transactionId = firstTransactionId();
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");
        transactionFacade.attachReceipt(user, transactionId, new AttachReceiptRequest(receiptId, version("bank_transaction", transactionId)));
        flush();

        transactionFacade.detachReceipt(user, transactionId, version("bank_transaction", transactionId));
        flush();

        assertThat(jdbcTemplate.queryForObject("SELECT receipt_id FROM bank_transaction WHERE id = ?", UUID.class, transactionId)).isNull();
    }

    @Test
    void deletesTransaction() {
        UUID transactionId = firstTransactionId();

        transactionFacade.deleteTransaction(user, transactionId);
        flush();

        assertThat(transactions()).extracting(GetWalletTransactionsResponse.Transaction::id).doesNotContain(transactionId);
    }

    @Test
    void walletBalanceChangesWithImportedAndDeletedTransactionsButNotWithReceipts() {
        jdbcTemplate.update("UPDATE wallet SET balance = 1000.00 WHERE id = ?", walletId);
        importSample();
        flush();
        BigDecimal imported = transactionsSum();
        assertThat(imported).isNotEqualByComparingTo("0");
        assertThat(balance()).isEqualByComparingTo(imported.add(new BigDecimal("1000.00")));

        importSample();
        flush();
        assertThat(balance()).isEqualByComparingTo(imported.add(new BigDecimal("1000.00")));

        UUID transactionId = transactions().getFirst().id();
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");
        transactionFacade.attachReceipt(user, transactionId, new AttachReceiptRequest(receiptId, version("bank_transaction", transactionId)));
        flush();
        assertThat(balance()).isEqualByComparingTo(imported.add(new BigDecimal("1000.00")));

        BigDecimal deleted = jdbcTemplate.queryForObject(
            "SELECT amount FROM bank_transaction WHERE id = ?", BigDecimal.class, transactionId);
        transactionFacade.deleteTransaction(user, transactionId);
        flush();
        assertThat(balance()).isEqualByComparingTo(imported.add(new BigDecimal("1000.00")).subtract(deleted));
    }

    @Test
    void transactionWithDebtsCannotBeDeleted() {
        UUID transactionId = firstTransactionId();
        UUID person = jdbcTemplate.queryForObject(
            "INSERT INTO person (id, created_date, owner_id, name) VALUES (gen_random_uuid(), now(), ?, 'Kasia') RETURNING id",
            UUID.class, user.id());
        jdbcTemplate.update("INSERT INTO debt (id, created_date, owner_id, person_id, transaction_id, wallet_id, amount) "
            + "SELECT gen_random_uuid(), now(), ?, ?, t.id, t.wallet_id, 1.00 FROM bank_transaction t WHERE t.id = ?", user.id(), person, transactionId);

        assertError(() -> transactionFacade.deleteTransaction(user, transactionId), AppRuntimeExceptionMessages.TRANSACTION_HAS_DEBTS);
    }

    @Test
    void transferToWalletWithoutMatchCreatesCounterpartAndUnmarkingRemovesIt() {
        UUID savings = createWallet(user.id(), "Oszczędności");
        UUID transactionId = firstTransactionId();
        BigDecimal amount = jdbcTemplate.queryForObject("SELECT amount FROM bank_transaction WHERE id = ?", BigDecimal.class, transactionId);

        transactionFacade.markTransfer(user, transactionId, new MarkTransferRequest(savings, version("bank_transaction", transactionId)));
        flush();

        UUID counterpart = jdbcTemplate.queryForObject("SELECT transfer_transaction_id FROM bank_transaction WHERE id = ?", UUID.class, transactionId);
        assertThat(jdbcTemplate.queryForObject("SELECT wallet_id FROM bank_transaction WHERE id = ?", UUID.class, counterpart)).isEqualTo(savings);
        assertThat(jdbcTemplate.queryForObject("SELECT amount FROM bank_transaction WHERE id = ?", BigDecimal.class, counterpart))
            .isEqualByComparingTo(amount.negate());
        assertThat(jdbcTemplate.queryForObject("SELECT transfer_transaction_id FROM bank_transaction WHERE id = ?", UUID.class, counterpart))
            .isEqualTo(transactionId);
        assertThat(balanceOf(savings)).isEqualByComparingTo(amount.negate());
        assertThat(transactions()).filteredOn(transaction -> transaction.id().equals(transactionId))
            .extracting(GetWalletTransactionsResponse.Transaction::transferWalletId).containsExactly(savings);
        assertError(() -> transactionFacade.deleteTransaction(user, transactionId), AppRuntimeExceptionMessages.TRANSACTION_IN_TRANSFER);

        transactionFacade.unmarkTransfer(user, transactionId, version("bank_transaction", transactionId));
        flush();

        assertThat(count("SELECT COUNT(*) FROM bank_transaction WHERE wallet_id = ?", savings)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT transfer_transaction_id FROM bank_transaction WHERE id = ?", UUID.class, transactionId)).isNull();
        assertThat(balanceOf(savings)).isEqualByComparingTo("0");
    }

    @Test
    void transferLinksMatchingTransactionAlreadyImportedIntoTargetWallet() {
        UUID savings = createWallet(user.id(), "Oszczędności");
        UUID transactionId = firstTransactionId();
        UUID incoming = jdbcTemplate.queryForObject("INSERT INTO bank_transaction (id, created_date, wallet_id, owner_id, transaction_date, "
                + "amount, import_key) SELECT gen_random_uuid(), now(), w.id, w.user_id, t.transaction_date + 2, -t.amount, 'incoming' "
                + "FROM wallet w, bank_transaction t WHERE w.id = ? AND t.id = ? RETURNING id",
            UUID.class, savings, transactionId);

        transactionFacade.markTransfer(user, transactionId, new MarkTransferRequest(savings, version("bank_transaction", transactionId)));
        flush();

        assertThat(jdbcTemplate.queryForObject("SELECT transfer_transaction_id FROM bank_transaction WHERE id = ?", UUID.class, transactionId))
            .isEqualTo(incoming);
        assertThat(count("SELECT COUNT(*) FROM bank_transaction WHERE wallet_id = ?", savings)).isEqualTo(1);
        assertThat(balanceOf(savings)).isEqualByComparingTo("0");

        transactionFacade.unmarkTransfer(user, incoming, version("bank_transaction", incoming));
        flush();

        assertThat(count("SELECT COUNT(*) FROM bank_transaction WHERE wallet_id = ?", savings)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT transfer_transaction_id FROM bank_transaction WHERE id = ?", UUID.class, transactionId)).isNull();
    }

    @Test
    void transferNeedsAnotherOwnWallet() {
        UUID transactionId = firstTransactionId();
        UUID strangersWallet = createWallet(createUser("transfer-stranger"), "Obcy");

        assertError(() -> transactionFacade.markTransfer(user, transactionId,
            new MarkTransferRequest(walletId, version("bank_transaction", transactionId))), AppRuntimeExceptionMessages.TRANSFER_SAME_WALLET);
        assertError(() -> transactionFacade.markTransfer(user, transactionId,
            new MarkTransferRequest(strangersWallet, version("bank_transaction", transactionId))), AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
    }

    @Test
    void transactionSplitIntoDebtsCannotBecomeTransfer() {
        UUID savings = createWallet(user.id(), "Oszczędności");
        UUID transactionId = firstTransactionId();
        UUID person = jdbcTemplate.queryForObject(
            "INSERT INTO person (id, created_date, owner_id, name) VALUES (gen_random_uuid(), now(), ?, 'Kasia') RETURNING id",
            UUID.class, user.id());
        jdbcTemplate.update("INSERT INTO debt (id, created_date, owner_id, person_id, transaction_id, wallet_id, amount) "
            + "SELECT gen_random_uuid(), now(), ?, ?, t.id, t.wallet_id, 1.00 FROM bank_transaction t WHERE t.id = ?", user.id(), person, transactionId);

        assertError(() -> transactionFacade.markTransfer(user, transactionId,
            new MarkTransferRequest(savings, version("bank_transaction", transactionId))), AppRuntimeExceptionMessages.TRANSACTION_HAS_DEBTS);
    }

    @Test
    void transferIsReportedInTransactionSummary() {
        UUID savings = createWallet(user.id(), "Oszczędności");
        UUID transactionId = firstTransactionId();
        transactionFacade.markTransfer(user, transactionId, new MarkTransferRequest(savings, version("bank_transaction", transactionId)));
        flush();

        assertThat(transactionFacade.findTransactionSummary(user, transactionId))
            .hasValueSatisfying(summary -> assertThat(summary.transfer()).isTrue());
    }

    @Test
    void someoneElsesTransactionIsNotFound() {
        UUID transactionId = firstTransactionId();
        AuthenticatedUser stranger = new AuthenticatedUser(createUser("stranger"));

        assertError(() -> transactionFacade.deleteTransaction(stranger, transactionId), AppRuntimeExceptionMessages.TRANSACTION_NOT_FOUND);
    }

    @Test
    void setsAndClearsCategoryOfTransactionWithoutReceipt() {
        UUID transactionId = firstTransactionId();
        UUID fuelId = insertCategory("Paliwo");
        long version = version("bank_transaction", transactionId);

        transactionFacade.updateCategory(user, transactionId, new UpdateTransactionCategoryRequest(fuelId, version));
        flush();

        assertThat(transaction(transactionId).categoryId()).isEqualTo(fuelId);
        assertThat(transaction(transactionId).receiptCategories()).isEmpty();
        assertThat(version("bank_transaction", transactionId)).isGreaterThan(version);

        transactionFacade.updateCategory(user, transactionId, new UpdateTransactionCategoryRequest(null, version("bank_transaction", transactionId)));
        flush();

        assertThat(transaction(transactionId).categoryId()).isNull();
    }

    @Test
    void rejectsUnknownCategory() {
        UUID transactionId = firstTransactionId();

        assertError(() -> transactionFacade.updateCategory(user, transactionId,
                new UpdateTransactionCategoryRequest(UNKNOWN_ID, version("bank_transaction", transactionId))),
            AppRuntimeExceptionMessages.PRODUCT_CATEGORY_NOT_FOUND);
    }

    @Test
    void updatingCategoryWithStaleVersionIsRejected() {
        UUID transactionId = firstTransactionId();

        assertError(() -> transactionFacade.updateCategory(user, transactionId, new UpdateTransactionCategoryRequest(null, 99L)),
            AppRuntimeExceptionMessages.VERSION_CONFLICT);
    }

    @Test
    void transactionWithReceiptSplitsItemPricesOfPreferredRevisionByProductCategory() {
        UUID transactionId = firstTransactionId();
        UUID ownId = insertCategory("Wakacje");
        UUID dairyId = insertCategory("Nabiał");
        UUID chemistryId = insertCategory("Chemia");
        UUID milk = insertProduct("Mleko");
        UUID cheese = insertProduct("Ser");
        UUID soap = insertProduct("Mydło");
        assignCategory(milk, dairyId);
        assignCategory(cheese, dairyId);
        assignCategory(soap, chemistryId);
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");
        UUID preferred = insertRevision(receiptId, "BIEDRONKA_JSON", "17.50", true, true, null);
        insertItem(preferred, "MLEKO", milk, "4.50");
        insertItem(preferred, "SER", cheese, "8.00");
        insertItem(preferred, "BULKA", null, "5.00");
        UUID other = insertRevision(receiptId, "BIEDRONKA_JSON", "5.00", true, null);
        insertItem(other, "MYDLO", soap, "5.00");
        transactionFacade.updateCategory(user, transactionId, new UpdateTransactionCategoryRequest(ownId, version("bank_transaction", transactionId)));
        flush();

        transactionFacade.attachReceipt(user, transactionId, new AttachReceiptRequest(receiptId, version("bank_transaction", transactionId)));
        flush();

        assertThat(transaction(transactionId).receiptCategories())
            .extracting(GetWalletTransactionsResponse.Transaction.ReceiptCategory::categoryId,
                category -> category.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple(dairyId, "12.5"), tuple(null, "5"));
        assertThat(transaction(transactionId).categoryId()).isEqualTo(ownId);
        assertError(() -> transactionFacade.updateCategory(user, transactionId,
                new UpdateTransactionCategoryRequest(null, version("bank_transaction", transactionId))),
            AppRuntimeExceptionMessages.TRANSACTION_CATEGORY_FROM_RECEIPT);

        transactionFacade.detachReceipt(user, transactionId, version("bank_transaction", transactionId));
        flush();

        assertThat(transaction(transactionId).receiptCategories()).isEmpty();
        assertThat(transaction(transactionId).categoryId()).isEqualTo(ownId);
    }

    private BigDecimal balance() {
        return jdbcTemplate.queryForObject("SELECT balance FROM wallet WHERE id = ?", BigDecimal.class, walletId);
    }

    private BigDecimal balanceOf(UUID walletId) {
        return jdbcTemplate.queryForObject("SELECT balance FROM wallet WHERE id = ?", BigDecimal.class, walletId);
    }

    private BigDecimal transactionsSum() {
        return jdbcTemplate.queryForObject("SELECT SUM(amount) FROM bank_transaction WHERE wallet_id = ?",
            BigDecimal.class, walletId);
    }

    private ImportTransactionsResponse importSample() {
        return transactionFacade.importTransactions(user, walletId, readResource(SAMPLE), BankStatementFormat.ALIOR_CSV);
    }

    private UUID firstTransactionId() {
        importSample();
        flush();
        return jdbcTemplate.queryForObject("SELECT id FROM bank_transaction WHERE wallet_id = ? ORDER BY transaction_date DESC LIMIT 1",
            UUID.class, walletId);
    }

    private GetWalletTransactionsResponse.Transaction transaction(UUID transactionId) {
        return transactions().stream().filter(transaction -> transaction.id().equals(transactionId)).findFirst().orElseThrow();
    }

    private UUID insertCategory(String name) {
        return jdbcTemplate.queryForObject(
            "INSERT INTO product_category (id, created_date, name) VALUES (gen_random_uuid(), now(), ?) RETURNING id", UUID.class, name);
    }

    private void insertItem(UUID revisionId, String name, UUID productId, String totalPrice) {
        jdbcTemplate.update("UPDATE receipt_item SET total_price = CAST(? AS numeric) WHERE id = ?", totalPrice, insertItem(revisionId, name, productId));
    }

    private void assignCategory(UUID productId, UUID categoryId) {
        jdbcTemplate.update("UPDATE product SET category_id = ? WHERE id = ?", categoryId, productId);
    }

    private List<GetWalletTransactionsResponse.Transaction> transactions() {
        return transactionFacade.getWalletTransactions(user, walletId, YearMonth.of(2026, 11)).transactions();
    }
}
