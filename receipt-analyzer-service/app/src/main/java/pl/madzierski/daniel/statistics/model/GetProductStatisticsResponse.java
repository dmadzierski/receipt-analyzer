package pl.madzierski.daniel.statistics.model;

import pl.madzierski.daniel.receipt.model.ProductPurchaseDto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

public record GetProductStatisticsResponse(
    BigDecimal totalSpent,
    List<Product> products
) {

    public GetProductStatisticsResponse(Collection<ProductPurchaseDto> purchases) {
        this(totalOf(purchases), products(purchases));
    }

    private static BigDecimal totalOf(Collection<ProductPurchaseDto> purchases) {
        return purchases.stream().map(ProductPurchaseDto::totalPrice).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<Product> products(Collection<ProductPurchaseDto> purchases) {
        Map<String, List<ProductPurchaseDto>> groups = new LinkedHashMap<>();
        purchases.forEach(purchase -> groups.computeIfAbsent(groupKey(purchase), key -> new ArrayList<>()).add(purchase));
        return groups.values().stream()
            .map(Product::new)
            .sorted(Comparator.comparing(Product::totalSpent).reversed().thenComparing(Product::name, Comparator.nullsLast(Comparator.naturalOrder())))
            .toList();
    }

    private static String groupKey(ProductPurchaseDto purchase) {
        if (purchase.productId() != null) return purchase.productId().toString();
        return "name:" + (purchase.name() == null ? "" : purchase.name().trim().toLowerCase(Locale.ROOT));
    }

    public record Product(
        UUID productId,
        String name,
        BigDecimal totalSpent,
        long purchaseCount,
        BigDecimal quantity,
        BigDecimal averageUnitPrice,
        BigDecimal minUnitPrice,
        BigDecimal maxUnitPrice
    ) {
        Product(List<ProductPurchaseDto> purchases) {
            this(purchases.getFirst().productId(),
                purchases.getFirst().name() == null ? null : purchases.getFirst().name().trim(),
                totalOf(purchases),
                purchases.stream().map(ProductPurchaseDto::receiptId).distinct().count(),
                quantityOf(purchases),
                averageUnitPrice(purchases),
                unitPrices(purchases).min(Comparator.naturalOrder()).orElse(null),
                unitPrices(purchases).max(Comparator.naturalOrder()).orElse(null));
        }

        private static BigDecimal quantityOf(List<ProductPurchaseDto> purchases) {
            return priced(purchases).map(ProductPurchaseDto::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        private static BigDecimal averageUnitPrice(List<ProductPurchaseDto> purchases) {
            BigDecimal quantity = quantityOf(purchases);
            if (quantity.signum() == 0) return null;
            BigDecimal spent = priced(purchases).map(ProductPurchaseDto::totalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
            return spent.divide(quantity, 2, RoundingMode.HALF_UP);
        }

        private static Stream<BigDecimal> unitPrices(List<ProductPurchaseDto> purchases) {
            return priced(purchases).map(purchase -> purchase.totalPrice().divide(purchase.amount(), 2, RoundingMode.HALF_UP));
        }

        private static Stream<ProductPurchaseDto> priced(List<ProductPurchaseDto> purchases) {
            return purchases.stream()
                .filter(purchase -> purchase.totalPrice() != null && purchase.amount() != null && purchase.amount().signum() > 0);
        }
    }
}
