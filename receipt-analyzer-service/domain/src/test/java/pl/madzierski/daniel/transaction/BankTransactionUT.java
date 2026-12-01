package pl.madzierski.daniel.transaction;

import org.junit.jupiter.api.Test;
import pl.madzierski.daniel.transaction.model.BankTransactionData;
import pl.madzierski.daniel.user.model.UserQuery;
import pl.madzierski.daniel.wallet.model.WalletQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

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

    private static BankTransaction transaction(String sender, String recipient) {
        BankTransactionData data = new BankTransactionData(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2),
            new BigDecimal("-10.00"), sender, null, recipient, null, "Zakupy");
        return BankTransaction.create(data, "key", new WalletQuery(UUID.randomUUID()), new UserQuery(UUID.randomUUID()));
    }
}
