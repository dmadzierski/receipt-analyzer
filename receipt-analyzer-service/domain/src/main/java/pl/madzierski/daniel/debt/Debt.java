package pl.madzierski.daniel.debt;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode
class Debt {

    private UUID id;
    private Long version;
    private LocalDateTime createdDate;
    private LocalDateTime modifiedDate;
    private UserQuery owner;
    private UUID walletId;
    private UUID personId;
    private UUID transactionId;
    private BigDecimal amount;

    static Debt create(UUID personId, UUID transactionId, UUID walletId, BigDecimal amount, UserQuery owner) {
        ensureAmount(amount);
        return builder()
            .owner(owner)
            .walletId(walletId)
            .personId(personId)
            .transactionId(transactionId)
            .amount(amount)
            .build();
    }

    static Debt restore(UUID id, Long version, LocalDateTime createdDate, LocalDateTime modifiedDate, UserQuery owner, UUID walletId,
                        UUID personId, UUID transactionId, BigDecimal amount) {
        return builder()
            .id(id)
            .version(version)
            .createdDate(createdDate)
            .modifiedDate(modifiedDate)
            .owner(owner)
            .walletId(walletId)
            .personId(personId)
            .transactionId(transactionId)
            .amount(amount)
            .build();
    }

    static boolean fitInExpense(BigDecimal debtsTotal, BigDecimal expenseAmount) {
        return debtsTotal.compareTo(expenseAmount.negate()) <= 0;
    }

    boolean belongsTo(UUID personId, UUID walletId) {
        return this.personId.equals(personId) && this.walletId.equals(walletId);
    }

    BigDecimal remaining(BigDecimal returned) {
        return amount.subtract(returned);
    }

    boolean canTake(BigDecimal allocation, BigDecimal returned) {
        return allocation.compareTo(remaining(returned)) <= 0;
    }

    boolean canChangeAmountTo(BigDecimal amount, BigDecimal returned) {
        return amount != null && amount.signum() > 0 && amount.compareTo(returned) >= 0;
    }

    void changeAmount(BigDecimal amount, BigDecimal returned) {
        if (!canChangeAmountTo(amount, returned))
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.DEBT_AMOUNT_INVALID);
        this.amount = amount;
    }

    private static void ensureAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0)
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.DEBT_AMOUNT_INVALID);
    }
}
