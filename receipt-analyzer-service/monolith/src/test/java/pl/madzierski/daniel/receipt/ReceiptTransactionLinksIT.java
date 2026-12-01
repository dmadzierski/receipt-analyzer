package pl.madzierski.daniel.receipt;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.receipt.model.GetWalletReceiptsResponse;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReceiptTransactionLinksIT extends IntegrationTest {

    @Autowired
    private ReceiptFacade receiptFacade;

    @Test
    void deletingReceiptDetachesItFromBankTransaction() {
        UUID userId = createUser("links-user");
        UUID walletId = createWallet(userId, "Konto");
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");
        UUID transactionId = jdbcTemplate.queryForObject(
            "INSERT INTO bank_transaction (id, created_date, wallet_id, owner_id, transaction_date, amount, import_key, receipt_id) "
                + "VALUES (gen_random_uuid(), now(), ?, ?, DATE '2026-11-26', -10.00, 'key', ?) RETURNING id",
            UUID.class, walletId, userId, receiptId);
        long versionBefore = version("bank_transaction", transactionId);

        receiptFacade.deleteReceipt(new AuthenticatedUser(userId), receiptId);
        flush();

        assertThat(jdbcTemplate.queryForObject("SELECT receipt_id FROM bank_transaction WHERE id = ?", UUID.class, transactionId)).isNull();
        assertThat(version("bank_transaction", transactionId)).isGreaterThan(versionBefore);
        assertThat(outboxEvents()).extracting(OutboxEvent::type).contains("BankTransactionChanged", "ReceiptDeleted");
    }

    @Test
    void attachableReceiptsComeFromAnyMonthAndSkipAttachedOnes() {
        UUID userId = createUser("attach-user");
        UUID walletId = createWallet(userId, "Konto");
        UUID october = insertReceipt(walletId, null, "Październik");
        insertRevision(october, "USER", "10.00", true, true, LocalDateTime.of(2026, 10, 30, 12, 0));
        UUID november = insertReceipt(walletId, null, "Listopad");
        insertRevision(november, "USER", "20.00", true, true, LocalDateTime.of(2026, 11, 2, 12, 0));
        UUID attached = insertReceipt(walletId, null, "Podpięty");
        jdbcTemplate.update("INSERT INTO bank_transaction (id, created_date, wallet_id, owner_id, transaction_date, amount, import_key, receipt_id) "
            + "VALUES (gen_random_uuid(), now(), ?, ?, DATE '2026-09-01', -5.00, 'key', ?)", walletId, userId, attached);
        flush();

        assertThat(receiptFacade.getAttachableReceipts(new AuthenticatedUser(userId), walletId).receipts())
            .extracting(GetWalletReceiptsResponse.Receipt::id)
            .containsExactly(november, october);
        assertError(() -> receiptFacade.getAttachableReceipts(new AuthenticatedUser(createUser("stranger")), walletId),
            AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
    }

    @Test
    void receiptIsInWalletOnlyForItsOwnerAndWallet() {
        UUID userId = createUser("owner");
        UUID walletId = createWallet(userId, "Konto");
        UUID receiptId = insertReceipt(walletId, null, "Biedronka");
        AuthenticatedUser owner = new AuthenticatedUser(userId);

        assertThat(receiptFacade.isReceiptInWallet(owner, receiptId, walletId)).isTrue();
        assertThat(receiptFacade.isReceiptInWallet(owner, receiptId, createWallet(userId, "Inne"))).isFalse();
        assertThat(receiptFacade.isReceiptInWallet(new AuthenticatedUser(createUser("stranger")), receiptId, walletId)).isFalse();
    }
}
