package pl.madzierski.daniel.debt.model;

import java.math.BigDecimal;
import java.util.UUID;

public record IncomingTransaction(UUID id, UUID walletId, BigDecimal amount, boolean transfer) {

    public boolean canCover(UUID repaymentWalletId, BigDecimal repaymentAmount) {
        return walletId.equals(repaymentWalletId) && amount.signum() > 0 && !transfer && repaymentAmount.compareTo(amount) <= 0;
    }
}
