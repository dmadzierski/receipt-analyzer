package pl.madzierski.daniel.debt.model;

import pl.madzierski.daniel.transaction.model.BankTransactionDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record GetIncomingTransactionsResponse(List<Transaction> transactions) {

    public GetIncomingTransactionsResponse(Collection<BankTransactionDto> transactions) {
        this(transactions.stream()
            .map(Transaction::new)
            .sorted(Comparator.comparing(Transaction::transactionDate).reversed())
            .toList());
    }

    public record Transaction(UUID id, LocalDate transactionDate, String counterparty, String description, BigDecimal amount) {

        Transaction(BankTransactionDto transaction) {
            this(transaction.id(), transaction.transactionDate(), transaction.senderName(), transaction.description(), transaction.amount());
        }
    }
}
