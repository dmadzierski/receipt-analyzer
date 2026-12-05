package pl.madzierski.daniel.transaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import pl.madzierski.daniel.common.entity.VersionedEntity;
import pl.madzierski.daniel.transaction.model.BankTransactionData;
import pl.madzierski.daniel.user.model.UserQuery;
import pl.madzierski.daniel.wallet.model.WalletQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "bank_transaction")
@Setter(AccessLevel.PRIVATE)
class SqlBankTransaction extends VersionedEntity {

    @Column(name = "wallet_id")
    private UUID walletId;
    @Column(name = "owner_id")
    private UUID ownerId;
    private LocalDate transactionDate;
    private LocalDate bookingDate;
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;
    private String senderName;
    private String senderAccount;
    private String recipientName;
    private String recipientAccount;
    private String description;
    private String importKey;
    @Column(name = "receipt_id")
    private UUID receiptId;
    @Column(name = "category_id")
    private UUID categoryId;
    @Column(name = "transfer_transaction_id")
    private UUID transferTransactionId;
    @Column(name = "transfer_wallet_id")
    private UUID transferWalletId;

    static SqlBankTransaction fromBankTransaction(BankTransaction transaction) {
        SqlBankTransaction sql = new SqlBankTransaction();
        sql.setId(transaction.getId());
        sql.setVersion(transaction.getVersion());
        sql.setCreatedDate(transaction.getCreatedDate());
        sql.setModifiedDate(transaction.getModifiedDate());
        sql.setWalletId(transaction.getWallet().id());
        sql.setOwnerId(transaction.getOwner().id());
        sql.setTransactionDate(transaction.getTransactionDate());
        sql.setBookingDate(transaction.getBookingDate());
        sql.setAmount(transaction.getAmount());
        sql.setSenderName(transaction.getSenderName());
        sql.setSenderAccount(transaction.getSenderAccount());
        sql.setRecipientName(transaction.getRecipientName());
        sql.setRecipientAccount(transaction.getRecipientAccount());
        sql.setDescription(transaction.getDescription());
        sql.setImportKey(transaction.getImportKey());
        sql.setReceiptId(transaction.getReceiptId());
        sql.setCategoryId(transaction.getCategoryId());
        sql.setTransferTransactionId(transaction.getTransferTransactionId());
        sql.setTransferWalletId(transaction.getTransferWalletId());
        return sql;
    }

    BankTransaction toBankTransaction() {
        return BankTransaction.restore(id, version, createdDate, modifiedDate, new WalletQuery(walletId), new UserQuery(ownerId),
            new BankTransactionData(transactionDate, bookingDate, amount, senderName, senderAccount, recipientName, recipientAccount, description),
            importKey, receiptId, categoryId, transferTransactionId, transferWalletId);
    }
}
