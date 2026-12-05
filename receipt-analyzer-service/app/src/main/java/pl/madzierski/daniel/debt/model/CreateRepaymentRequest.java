package pl.madzierski.daniel.debt.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateRepaymentRequest(
    @NotNull
    UUID walletId,
    @NotNull
    UUID personId,
    @NotNull
    LocalDate date,
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 2)
    BigDecimal amount,
    @NotNull
    RepaymentKind kind,
    @Size(max = 255)
    String description,
    UUID categoryId,
    UUID transactionId,
    @NotEmpty
    List<@Valid Allocation> allocations) {

    public record Allocation(
        @NotNull
        UUID debtId,
        @NotNull
        @Positive
        @Digits(integer = 12, fraction = 2)
        BigDecimal amount) {
    }
}
