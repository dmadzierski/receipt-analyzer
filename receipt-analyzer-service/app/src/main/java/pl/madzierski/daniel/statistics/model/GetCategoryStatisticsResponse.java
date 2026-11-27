package pl.madzierski.daniel.statistics.model;

import pl.madzierski.daniel.transaction.model.CategorySpendingDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public record GetCategoryStatisticsResponse(
    BigDecimal totalSpent,
    List<Category> categories
) {

    public GetCategoryStatisticsResponse(Collection<CategorySpendingDto> spending) {
        this(sum(spending), categories(spending));
    }

    private static BigDecimal sum(Collection<CategorySpendingDto> spending) {
        return spending.stream().map(CategorySpendingDto::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<Category> categories(Collection<CategorySpendingDto> spending) {
        Map<UUID, List<CategorySpendingDto>> byCategory = new HashMap<>();
        spending.forEach(item -> byCategory.computeIfAbsent(item.categoryId(), key -> new ArrayList<>()).add(item));
        return byCategory.entrySet().stream()
            .map(entry -> new Category(entry.getKey(), entry.getValue()))
            .sorted(Comparator.comparing(Category::amount).reversed())
            .toList();
    }

    public record Category(UUID categoryId, BigDecimal amount, List<Product> products, List<Transaction> transactions) {

        Category(UUID categoryId, List<CategorySpendingDto> spending) {
            this(categoryId, sum(spending), products(spending), transactions(spending));
        }

        private static List<Product> products(List<CategorySpendingDto> spending) {
            Map<String, List<CategorySpendingDto>> groups = new LinkedHashMap<>();
            spending.stream()
                .filter(CategorySpendingDto::receiptItem)
                .forEach(item -> groups.computeIfAbsent(productKey(item), key -> new ArrayList<>()).add(item));
            return groups.values().stream()
                .map(Product::new)
                .sorted(Comparator.comparing(Product::amount).reversed())
                .toList();
        }

        private static String productKey(CategorySpendingDto item) {
            if (item.productId() != null) return item.productId().toString();
            return "name:" + (item.itemName() == null ? "" : item.itemName().trim().toLowerCase(Locale.ROOT));
        }

        private static List<Transaction> transactions(List<CategorySpendingDto> spending) {
            return spending.stream()
                .filter(item -> !item.receiptItem())
                .map(Transaction::new)
                .sorted(Comparator.comparing(Transaction::transactionDate).reversed())
                .toList();
        }
    }

    public record Product(UUID productId, String name, BigDecimal amount, long itemCount) {

        Product(List<CategorySpendingDto> items) {
            this(items.getFirst().productId(),
                items.getFirst().itemName() == null ? null : items.getFirst().itemName().trim(),
                sum(items),
                items.size());
        }
    }

    public record Transaction(UUID id, LocalDate transactionDate, String counterparty, String description, BigDecimal amount) {

        Transaction(CategorySpendingDto item) {
            this(item.transactionId(), item.transactionDate(), item.counterparty(), item.description(), item.amount());
        }
    }
}
