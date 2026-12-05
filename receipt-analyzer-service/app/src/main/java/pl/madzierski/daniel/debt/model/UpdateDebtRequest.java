package pl.madzierski.daniel.debt.model;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record UpdateDebtRequest(
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 2)
    BigDecimal amount,
    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 2)
    BigDecimal returnedAmount,
    @NotNull
    Long version) {
}
