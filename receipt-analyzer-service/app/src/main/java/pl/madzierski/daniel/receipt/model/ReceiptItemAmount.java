package pl.madzierski.daniel.receipt.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ReceiptItemAmount(UUID productId, String name, BigDecimal totalPrice) {
}
