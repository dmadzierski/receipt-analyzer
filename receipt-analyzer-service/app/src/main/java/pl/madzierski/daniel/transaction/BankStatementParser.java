package pl.madzierski.daniel.transaction;

import pl.madzierski.daniel.transaction.model.BankStatementFormat;
import pl.madzierski.daniel.transaction.model.BankTransactionData;

import java.util.List;

public interface BankStatementParser {
    BankStatementFormat format();

    List<BankTransactionData> parse(byte[] content);
}
