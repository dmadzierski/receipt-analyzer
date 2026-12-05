package pl.madzierski.daniel.transaction;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.transaction.model.BankTransactionData;
import pl.madzierski.daniel.user.model.UserQuery;
import pl.madzierski.daniel.wallet.model.WalletQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode
class BankTransaction {
    private static final String TRANSFER_KEY_PREFIX = "transfer:";

    private UUID id;
    private Long version;
    private LocalDateTime createdDate;
    private LocalDateTime modifiedDate;
    private WalletQuery wallet;
    private UserQuery owner;
    private LocalDate transactionDate;
    private LocalDate bookingDate;
    private BigDecimal amount;
    private String senderName;
    private String senderAccount;
    private String recipientName;
    private String recipientAccount;
    private String description;
    private String importKey;
    private UUID receiptId;
    private UUID categoryId;
    private UUID transferTransactionId;
    private UUID transferWalletId;

    static BankTransaction create(BankTransactionData data, String importKey, WalletQuery wallet, UserQuery owner) {
        return builder()
            .wallet(wallet)
            .owner(owner)
            .transactionDate(data.transactionDate())
            .bookingDate(data.bookingDate())
            .amount(data.amount())
            .senderName(data.senderName())
            .senderAccount(data.senderAccount())
            .recipientName(data.recipientName())
            .recipientAccount(data.recipientAccount())
            .description(data.description())
            .importKey(importKey)
            .build();
    }

    static BankTransaction restore(UUID id, Long version, LocalDateTime createdDate, LocalDateTime modifiedDate,
                                   WalletQuery wallet, UserQuery owner, BankTransactionData data,
                                   String importKey, UUID receiptId, UUID categoryId, UUID transferTransactionId,
                                   UUID transferWalletId) {
        return builder()
            .id(id)
            .version(version)
            .createdDate(createdDate)
            .modifiedDate(modifiedDate)
            .wallet(wallet)
            .owner(owner)
            .transactionDate(data.transactionDate())
            .bookingDate(data.bookingDate())
            .amount(data.amount())
            .senderName(data.senderName())
            .senderAccount(data.senderAccount())
            .recipientName(data.recipientName())
            .recipientAccount(data.recipientAccount())
            .description(data.description())
            .importKey(importKey)
            .receiptId(receiptId)
            .categoryId(categoryId)
            .transferTransactionId(transferTransactionId)
            .transferWalletId(transferWalletId)
            .build();
    }

    void attachReceipt(UUID receiptId) {
        this.receiptId = receiptId;
    }

    void detachReceipt() {
        this.receiptId = null;
    }

    void changeCategory(UUID categoryId) {
        this.categoryId = categoryId;
    }

    static BankTransaction transferCounterpart(BankTransaction source, WalletQuery wallet) {
        return builder()
            .wallet(wallet)
            .owner(source.owner)
            .transactionDate(source.transactionDate)
            .bookingDate(source.bookingDate)
            .amount(source.amount.negate())
            .senderName(source.senderName)
            .senderAccount(source.senderAccount)
            .recipientName(source.recipientName)
            .recipientAccount(source.recipientAccount)
            .description(source.description)
            .importKey(TRANSFER_KEY_PREFIX + source.id)
            .build();
    }

    void linkTransfer(BankTransaction counterpart) {
        if (isTransfer() || counterpart.wallet.id().equals(wallet.id()))
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.TRANSFER_INVALID);
        this.transferTransactionId = counterpart.id;
        this.transferWalletId = counterpart.wallet.id();
    }

    void unlinkTransfer() {
        this.transferTransactionId = null;
        this.transferWalletId = null;
    }

    boolean isTransfer() {
        return transferTransactionId != null;
    }

    boolean isTransferCounterpart() {
        return importKey != null && importKey.startsWith(TRANSFER_KEY_PREFIX);
    }

    BankTransactionData data() {
        return new BankTransactionData(transactionDate, bookingDate, amount, senderName, senderAccount, recipientName, recipientAccount, description);
    }
}
