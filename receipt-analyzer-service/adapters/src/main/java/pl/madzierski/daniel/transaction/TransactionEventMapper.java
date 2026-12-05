package pl.madzierski.daniel.transaction;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import pl.madzierski.daniel.transaction.event.BankTransactionChanged;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class TransactionEventMapper {
    static BankTransactionChanged changed(BankTransaction transaction) {
        return new BankTransactionChanged(transaction.getId(), transaction.getVersion(), transaction.getWallet().id(),
            transaction.getOwner().id(), transaction.getTransactionDate(), transaction.getBookingDate(), transaction.getAmount(),
            transaction.getSenderName(),
            transaction.getSenderAccount(), transaction.getRecipientName(), transaction.getRecipientAccount(),
            transaction.getDescription(), transaction.getReceiptId(), transaction.getCategoryId(), transaction.getTransferTransactionId(),
            transaction.getTransferWalletId(),
            transaction.getCreatedDate());
    }
}
