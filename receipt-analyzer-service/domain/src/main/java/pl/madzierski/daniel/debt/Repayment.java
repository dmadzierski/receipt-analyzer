package pl.madzierski.daniel.debt;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pl.madzierski.daniel.debt.model.RepaymentAllocation;
import pl.madzierski.daniel.debt.model.RepaymentKind;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode
class Repayment {

    private UUID id;
    private Long version;
    private LocalDateTime createdDate;
    private LocalDateTime modifiedDate;
    private UserQuery owner;
    private UUID walletId;
    private UUID personId;
    private LocalDate date;
    private BigDecimal amount;
    private RepaymentKind kind;
    private String description;
    private UUID categoryId;
    private UUID transactionId;
    private List<RepaymentAllocation> allocations;

    static Repayment create(UUID walletId, UUID personId, LocalDate date, BigDecimal amount, RepaymentKind kind, String description,
                            UUID categoryId, UUID transactionId, List<RepaymentAllocation> allocations, UserQuery owner) {
        if (amount == null || amount.signum() <= 0 || date == null || kind == null)
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.REPAYMENT_INVALID);
        if (!kind.accepts(categoryId, transactionId))
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.REPAYMENT_INVALID);
        if (allocations == null || allocations.isEmpty()
            || allocations.stream().anyMatch(allocation -> allocation.amount() == null || allocation.amount().signum() <= 0)
            || !hasDistinctDebts(allocations) || !allocationsAddUpTo(amount, allocations))
            throw new AppIllegalStateException(AppIllegalStateExceptionMessages.REPAYMENT_ALLOCATION_INVALID);
        return builder()
            .owner(owner)
            .walletId(walletId)
            .personId(personId)
            .date(date)
            .amount(amount)
            .kind(kind)
            .description(description == null || description.isBlank() ? null : description.trim())
            .categoryId(categoryId)
            .transactionId(transactionId)
            .allocations(List.copyOf(allocations))
            .build();
    }

    static Repayment restore(UUID id, Long version, LocalDateTime createdDate, LocalDateTime modifiedDate, UserQuery owner, UUID walletId,
                             UUID personId, LocalDate date, BigDecimal amount, RepaymentKind kind, String description, UUID categoryId,
                             UUID transactionId, List<RepaymentAllocation> allocations) {
        return builder()
            .id(id)
            .version(version)
            .createdDate(createdDate)
            .modifiedDate(modifiedDate)
            .owner(owner)
            .walletId(walletId)
            .personId(personId)
            .date(date)
            .amount(amount)
            .kind(kind)
            .description(description)
            .categoryId(categoryId)
            .transactionId(transactionId)
            .allocations(List.copyOf(allocations))
            .build();
    }

    static boolean hasDistinctDebts(List<RepaymentAllocation> allocations) {
        return allocations.stream().map(RepaymentAllocation::debtId).distinct().count() == allocations.size();
    }

    static boolean allocationsAddUpTo(BigDecimal amount, List<RepaymentAllocation> allocations) {
        return allocations.stream().map(RepaymentAllocation::amount).reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(amount) == 0;
    }

    BigDecimal walletBalanceChange() {
        return kind.changesWalletBalance() ? amount : BigDecimal.ZERO;
    }
}
