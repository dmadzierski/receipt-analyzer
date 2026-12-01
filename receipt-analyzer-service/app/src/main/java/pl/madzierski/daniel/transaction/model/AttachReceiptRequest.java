package pl.madzierski.daniel.transaction.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AttachReceiptRequest(@NotNull UUID receiptId, @NotNull Long version) {
}
