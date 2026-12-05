package pl.madzierski.daniel.debt.model;

import java.util.UUID;

public enum RepaymentKind {
    CASH,
    TRANSFER,
    PURCHASE,
    OTHER;

    public boolean changesWalletBalance() {
        return this == CASH;
    }

    public boolean requiresTransaction() {
        return this == TRANSFER;
    }

    public boolean allowsCategory() {
        return this == PURCHASE;
    }

    public boolean accepts(UUID categoryId, UUID transactionId) {
        return requiresTransaction() == (transactionId != null) && (allowsCategory() || categoryId == null);
    }
}
