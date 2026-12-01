package pl.madzierski.daniel.transaction;

import lombok.AllArgsConstructor;
import pl.madzierski.daniel.product_dict.ProductCategoryUsage;

import java.util.UUID;

@AllArgsConstructor
class TransactionCategoryUsage implements ProductCategoryUsage {

    private final BankTransactionRepository transactionRepository;

    @Override
    public boolean isCategoryUsed(UUID productCategoryId) {
        return transactionRepository.isCategoryUsed(productCategoryId);
    }
}
