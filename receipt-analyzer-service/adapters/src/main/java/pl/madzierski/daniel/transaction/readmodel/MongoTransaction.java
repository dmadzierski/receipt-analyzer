package pl.madzierski.daniel.transaction.readmodel;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import pl.madzierski.daniel.transaction.event.BankTransactionChanged;
import pl.madzierski.daniel.transaction.model.BankTransactionDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Document("transactions")
@CompoundIndex(def = "{'walletId': 1, 'ownerId': 1, 'transactionDate': -1}")
record MongoTransaction(
    @Id UUID id,
    long version,
    UUID walletId,
    UUID ownerId,
    LocalDate transactionDate,
    LocalDate bookingDate,
    BigDecimal amount,
    String senderName,
    String senderAccount,
    String recipientName,
    String recipientAccount,
    String description,
    UUID receiptId,
    UUID categoryId,
    UUID transferTransactionId,
    UUID transferWalletId
) {
    static MongoTransaction fromEvent(BankTransactionChanged event) {
        return new MongoTransaction(event.id(), event.version(), event.walletId(), event.ownerId(), event.transactionDate(),
            event.bookingDate(), event.amount(), event.senderName(), event.senderAccount(),
            event.recipientName(), event.recipientAccount(), event.description(), event.receiptId(),
            event.categoryId(), event.transferTransactionId(), event.transferWalletId());
    }

    BankTransactionDto toDto() {
        return new BankTransactionDto(id, version, transactionDate, bookingDate, amount, senderName, senderAccount,
            recipientName, recipientAccount, description, receiptId, categoryId,
            transferTransactionId, transferWalletId);
    }
}
