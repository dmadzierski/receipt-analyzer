package pl.madzierski.daniel.transaction.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MarkTransferRequest(
    @NotNull
    UUID walletId,
    @NotNull
    Long version) {
}
