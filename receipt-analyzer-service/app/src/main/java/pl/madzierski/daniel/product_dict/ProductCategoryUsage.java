package pl.madzierski.daniel.product_dict;

import java.util.UUID;

public interface ProductCategoryUsage {
    boolean isCategoryUsed(UUID productCategoryId);
}
