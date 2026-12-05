package pl.madzierski.daniel.transaction;

import org.junit.jupiter.api.Test;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.transaction.model.BankTransactionData;
import pl.madzierski.daniel.user.model.UserQuery;
import pl.madzierski.daniel.wallet.model.WalletQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankTransactionUT {

    @Test
    void attachesAndDetachesReceipt() {
        BankTransaction transaction = transaction("Jan", "Sklep");
        UUID receiptId = UUID.randomUUID();

        transaction.attachReceipt(receiptId);
        assertThat(transaction.getReceiptId()).isEqualTo(receiptId);

        transaction.detachReceipt();
        assertThat(transaction.getReceiptId()).isNull();
    }

    @Test
    void changesAndClearsCategory() {
        BankTransaction transaction = transaction("Jan", "Sklep");
        UUID fuel = UUID.randomUUID();

        transaction.changeCategory(fuel);
        assertThat(transaction.getCategoryId()).isEqualTo(fuel);

        transaction.changeCategory(null);
        assertThat(transaction.getCategoryId()).isNull();
    }

    @Test
    void categoryCannotChangeWhileReceiptIsAttached() {
        BankTransaction transaction = transaction("Jan", "Sklep");
        transaction.attachReceipt(UUID.randomUUID());

        assertThat(transaction.canChangeCategory()).isFalse();
        assertThatThrownBy(() -> transaction.changeCategory(UUID.randomUUID()))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.TRANSACTION_CATEGORY_INVALID);
    }

    @Test
    void transferMatchesTheClosestOppositeAmountWithinThreeDays() {
        WalletQuery savings = new WalletQuery(UUID.randomUUID());
        BankTransaction source = transaction("-100.00", LocalDate.of(2026, 11, 10), new WalletQuery(UUID.randomUUID()));
        BankTransaction twoDaysLater = transaction("100.00", LocalDate.of(2026, 11, 12), savings);
        BankTransaction nextDay = transaction("100.00", LocalDate.of(2026, 11, 11), savings);
        BankTransaction tooLate = transaction("100.00", LocalDate.of(2026, 11, 14), savings);
        BankTransaction otherAmount = transaction("99.00", LocalDate.of(2026, 11, 10), savings);

        assertThat(source.transferMatchAmount()).isEqualByComparingTo("100.00");
        assertThat(source.transferMatchFrom()).isEqualTo(LocalDate.of(2026, 11, 7));
        assertThat(source.transferMatchTo()).isEqualTo(LocalDate.of(2026, 11, 13));
        assertThat(source.closestTransferMatch(List.of(twoDaysLater, nextDay, tooLate, otherAmount))).contains(nextDay);
        assertThat(source.closestTransferMatch(List.of(tooLate, otherAmount))).isEmpty();
    }

    @Test
    void transferCannotLinkWithinOneWalletAndLinkedTransactionCannotBeDeleted() {
        WalletQuery wallet = new WalletQuery(UUID.randomUUID());
        BankTransaction source = transaction("-100.00", LocalDate.of(2026, 11, 10), wallet);
        BankTransaction sameWallet = transaction("100.00", LocalDate.of(2026, 11, 10), wallet);
        BankTransaction otherWallet = BankTransaction.restore(UUID.randomUUID(), 0L, null, null, new WalletQuery(UUID.randomUUID()),
            new UserQuery(UUID.randomUUID()), sameWallet.data(), "key", null, null, null, null);

        assertThat(source.isInWallet(wallet.id())).isTrue();
        assertThatThrownBy(() -> source.linkTransfer(sameWallet))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.TRANSFER_INVALID);
        assertThat(source.canBeDeleted()).isTrue();

        source.linkTransfer(otherWallet);

        assertThat(source.canBeDeleted()).isFalse();
    }

    private static BankTransaction transaction(String amount, LocalDate date, WalletQuery wallet) {
        BankTransactionData data = new BankTransactionData(date, date, new BigDecimal(amount), "Jan", null, "Jan", null, "Przelew własny");
        return BankTransaction.create(data, "key", wallet, new UserQuery(UUID.randomUUID()));
    }

    private static BankTransaction transaction(String sender, String recipient) {
        BankTransactionData data = new BankTransactionData(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2),
            new BigDecimal("-10.00"), sender, null, recipient, null, "Zakupy");
        return BankTransaction.create(data, "key", new WalletQuery(UUID.randomUUID()), new UserQuery(UUID.randomUUID()));
    }
}
