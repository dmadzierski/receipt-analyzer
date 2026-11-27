package pl.madzierski.daniel.receipt.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductPurchaseDto(UUID receiptId, UUID productId, String name, BigDecimal amount, BigDecimal totalPrice) {
}
