package pl.madzierski.daniel.wallet.model;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateWalletBalanceRequest(
    @NotNull
    @Digits(integer = 12, fraction = 2)
    BigDecimal balance,
    @NotNull
    Long version) {
}
