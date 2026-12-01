package pl.madzierski.daniel.transaction;

import org.junit.jupiter.api.Test;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.transaction.impl.AliorCsvParser;
import pl.madzierski.daniel.transaction.model.BankTransactionData;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AliorCsvParserUT {

    private final AliorCsvParser parser = new AliorCsvParser();

    @Test
    void parsesRowsAfterCriteriaLine() {
        List<BankTransactionData> transactions = parser.parse(sample());

        assertThat(transactions).hasSize(6);
        BankTransactionData first = transactions.getFirst();
        assertThat(first.transactionDate()).isEqualTo(LocalDate.of(2026, 11, 26));
        assertThat(first.bookingDate()).isEqualTo(LocalDate.of(2026, 11, 26));
        assertThat(first.amount()).isEqualByComparingTo("-135.00");
        assertThat(first.senderName()).isEqualTo("Jan Kowalski");
        assertThat(first.recipientName()).isEqualTo("Sklep Testowy");
        assertThat(first.senderAccount()).isEqualTo("11111111111111111111111111");
        assertThat(first.recipientAccount()).isEqualTo("22222222222222222222222222");
        assertThat(first.description()).isEqualTo("Przelew na telefon BLIK");
    }

    @Test
    void keepsCardPaymentsWithoutNamesAndAccounts() {
        BankTransactionData card = parser.parse(sample()).get(1);

        assertThat(card.bookingDate()).isEqualTo(LocalDate.of(2026, 11, 24));
        assertThat(card.senderName()).isNull();
        assertThat(card.recipientAccount()).isNull();
        assertThat(card.description()).isEqualTo("GLOVO PODGLZB47 LODZ PL");
    }

    @Test
    void readsAmountsWithThousandSeparator() {
        BankTransactionData income = parser.parse(sample()).get(3);

        assertThat(income.amount()).isEqualByComparingTo(new BigDecimal("1915.00"));
    }

    @Test
    void keepsQuotesInsideUnquotedFields() {
        BankTransactionData blik = parser.parse(sample()).get(4);

        assertThat(blik.recipientName()).isEqualTo("\"PKP INFORMATYKA\" SPÓŁKA");
        assertThat(blik.recipientAccount()).isNull();
    }

    @Test
    void takesAmountInAccountCurrencyWhenOperationWasInAnotherCurrency() {
        String csv = """
            Data transakcji;Data księgowania;Nazwa nadawcy;Nazwa odbiorcy;Szczegóły transakcji;Kwota operacji;Waluta operacji;Kwota w walucie rachunku;Waluta rachunku
            05.10.2026;06.10.2026;;;HOTEL BERLIN DE;-20,00;EUR;-86,40;PLN
            """;

        assertThat(parser.parse(csv.getBytes(StandardCharsets.UTF_8)).getFirst().amount()).isEqualByComparingTo("-86.40");
    }

    @Test
    void readsWindows1250EncodedFile() {
        byte[] windows1250 = new String(sample(), StandardCharsets.UTF_8).getBytes(Charset.forName("windows-1250"));

        assertThat(parser.parse(windows1250).get(2).description()).isEqualTo("Przelew własny");
    }

    @Test
    void readsCommaSeparatedFileWithIsoDates() {
        String csv = """
            Data transakcji,Data księgowania,Nazwa nadawcy,Nazwa odbiorcy,Szczegóły transakcji,Kwota operacji,Waluta operacji
            2026-10-05,2026-10-05,Jan,Sklep,Zakupy,-23.95,PLN
            """;

        BankTransactionData transaction = parser.parse(csv.getBytes(StandardCharsets.UTF_8)).getFirst();

        assertThat(transaction.transactionDate()).isEqualTo(LocalDate.of(2026, 10, 5));
        assertThat(transaction.amount()).isEqualByComparingTo("-23.95");
    }

    @Test
    void rejectsFileWithoutTransactionHeader() {
        byte[] content = "a;b;c\n1;2;3\n".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> parser.parse(content)).isInstanceOf(AppRuntimeException.class);
    }

    private static byte[] sample() {
        try (InputStream stream = AliorCsvParserUT.class.getResourceAsStream("/transactions/alior_history_sample.csv")) {
            return stream.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
