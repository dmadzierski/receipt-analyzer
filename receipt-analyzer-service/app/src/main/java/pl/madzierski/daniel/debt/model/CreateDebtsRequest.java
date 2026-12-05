package pl.madzierski.daniel.debt.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateDebtsRequest(
    @NotNull
    UUID transactionId,
    @NotEmpty
    List<@Valid NewDebt> debts) {

    public record NewDebt(
        @NotNull
        UUID personId,
        @NotNull
        @Positive
        @Digits(integer = 12, fraction = 2)
        BigDecimal amount) {
    }
}
