package pl.madzierski.daniel.transaction;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import pl.madzierski.daniel.transaction.model.BankTransactionData;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class TransactionImportKeys {

    static List<String> of(List<BankTransactionData> transactions) {
        Map<String, Integer> occurrences = new HashMap<>();
        List<String> keys = new ArrayList<>(transactions.size());
        for (BankTransactionData transaction : transactions) {
            String content = content(transaction);
            int occurrence = occurrences.merge(content, 1, Integer::sum);
            keys.add(sha256(content + "|#" + occurrence));
        }
        return keys;
    }

    private static String content(BankTransactionData transaction) {
        return String.join("|", Stream.of(
                transaction.transactionDate(),
                transaction.bookingDate(),
                plain(transaction.amount()),
                transaction.senderAccount(),
                transaction.recipientAccount(),
                transaction.description())
            .map(value -> Objects.toString(value, ""))
            .toList());
    }

    private static String plain(BigDecimal amount) {
        return amount == null ? null : amount.stripTrailingZeros().toPlainString();
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
