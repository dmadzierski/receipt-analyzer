package pl.madzierski.daniel.wallet.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateWalletRequest(
    @NotBlank
    @Size(max = 30)
    String name,
    @NotNull
    Long version) {
}
