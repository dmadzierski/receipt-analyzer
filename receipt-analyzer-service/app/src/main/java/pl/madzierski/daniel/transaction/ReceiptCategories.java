package pl.madzierski.daniel.transaction;

import pl.madzierski.daniel.receipt.model.ReceiptItemAmount;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

record ReceiptCategories(Map<UUID, List<ReceiptItemAmount>> items, Map<UUID, UUID> categoryIds) {

    List<ReceiptItemAmount> pricedItems(UUID receiptId) {
        if (receiptId == null) return List.of();
        return items.getOrDefault(receiptId, List.of()).stream().filter(item -> item.totalPrice() != null).toList();
    }

    UUID categoryOf(ReceiptItemAmount item) {
        return item.productId() == null ? null : categoryIds.get(item.productId());
    }

    Map<UUID, Map<UUID, BigDecimal>> amountsByReceipt() {
        Map<UUID, Map<UUID, BigDecimal>> result = new HashMap<>();
        items.keySet().forEach(receiptId -> {
            Map<UUID, BigDecimal> amounts = new HashMap<>();
            pricedItems(receiptId).forEach(item -> amounts.merge(categoryOf(item), item.totalPrice(), BigDecimal::add));
            result.put(receiptId, amounts);
        });
        return result;
    }
}
