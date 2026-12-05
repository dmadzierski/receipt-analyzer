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
    private UUID personId;
    private UUID transactionId;
    private BigDecimal amount;
    private BigDecimal returnedAmount;

    static Debt create(UUID personId, UUID transactionId, BigDecimal amount, UserQuery owner) {
        ensureAmounts(amount, BigDecimal.ZERO);
        return builder()
            .owner(owner)
            .personId(personId)
            .transactionId(transactionId)
            .amount(amount)
            .returnedAmount(BigDecimal.ZERO)
            .build();
    }

    static Debt restore(UUID id, Long version, LocalDateTime createdDate, LocalDateTime modifiedDate, UserQuery owner, UUID personId,
                        UUID transactionId, BigDecimal amount, BigDecimal returnedAmount) {
        return builder()
            .id(id)
            .version(version)
            .createdDate(createdDate)
            .modifiedDate(modifiedDate)
            .owner(owner)
            .personId(personId)
            .transactionId(transactionId)
            .amount(amount)
            .returnedAmount(returnedAmount)
            .build();
    }

    void change(BigDecimal amount, BigDecimal returnedAmount) {
        ensureAmounts(amount, returnedAmount);
        this.amount = amount;
        this.returnedAmount = returnedAmount;
    }

    BigDecimal remaining() {
        return amount.subtract(returnedAmount);
    }

    private static void ensureAmounts(BigDecimal amount, BigDecimal returnedAmount) {
        if (amount == null || amount.signum() <= 0)
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.DEBT_AMOUNT_INVALID);
        if (returnedAmount == null || returnedAmount.signum() < 0 || returnedAmount.compareTo(amount) > 0)
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.DEBT_RETURNED_AMOUNT_INVALID);
    }
}
