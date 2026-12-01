package pl.madzierski.daniel.transaction.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateTransactionCategoryRequest(UUID categoryId, @NotNull Long version) {
}
