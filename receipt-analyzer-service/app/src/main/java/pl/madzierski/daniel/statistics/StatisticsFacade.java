package pl.madzierski.daniel.statistics;

import lombok.AllArgsConstructor;
import pl.madzierski.daniel.debt.DebtFacade;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.receipt.ReceiptFacade;
import pl.madzierski.daniel.statistics.model.GetCategoryStatisticsResponse;
import pl.madzierski.daniel.statistics.model.GetProductStatisticsResponse;
import pl.madzierski.daniel.transaction.TransactionFacade;
import pl.madzierski.daniel.transaction.model.CategorySpendingDto;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@AllArgsConstructor
public class StatisticsFacade {

    private final ReceiptFacade receiptFacade;
    private final TransactionFacade transactionFacade;
    private final DebtFacade debtFacade;

    GetProductStatisticsResponse getProductStatistics(AuthenticatedUser user, Collection<UUID> walletIds, LocalDate from, LocalDate to) {
        ensurePeriod(from, to);
        return new GetProductStatisticsResponse(receiptFacade.findPreferredPurchases(user, walletIds, from.atStartOfDay(),
            to.plusDays(1).atStartOfDay()));
    }

    GetCategoryStatisticsResponse getCategoryStatistics(AuthenticatedUser user, Collection<UUID> walletIds, LocalDate from, LocalDate to,
                                                        boolean includeTransfers) {
        ensurePeriod(from, to);
        List<CategorySpendingDto> spending = transactionFacade.findCategorySpending(user, walletIds, from, to.plusDays(1), includeTransfers);
        Map<UUID, BigDecimal> debts = debtFacade.findDebtTotalsByTransactionIds(user,
            spending.stream().map(CategorySpendingDto::transactionId).distinct().toList());
        List<CategorySpendingDto> ownSpending = new ArrayList<>(subtractDebts(spending, debts));
        ownSpending.addAll(debtFacade.findPurchaseRepayments(user, walletIds, from, to.plusDays(1)));
        return new GetCategoryStatisticsResponse(ownSpending);
    }

    private static List<CategorySpendingDto> subtractDebts(List<CategorySpendingDto> spending, Map<UUID, BigDecimal> debts) {
        if (debts.isEmpty()) return spending;
        Map<UUID, BigDecimal> totals = spending.stream()
            .collect(Collectors.toMap(CategorySpendingDto::transactionId, CategorySpendingDto::amount, BigDecimal::add));
        return spending.stream()
            .map(item -> reduceByDebt(item, totals.get(item.transactionId()), debts.get(item.transactionId())))
            .filter(item -> item.amount().signum() != 0)
            .toList();
    }

    private static CategorySpendingDto reduceByDebt(CategorySpendingDto item, BigDecimal total, BigDecimal debt) {
        if (debt == null || total.signum() <= 0) return item;
        BigDecimal share = total.subtract(debt).max(BigDecimal.ZERO).divide(total, 10, RoundingMode.HALF_UP);
        return new CategorySpendingDto(item.categoryId(), item.amount().multiply(share).setScale(2, RoundingMode.HALF_UP),
            item.transactionId(), item.transactionDate(), item.counterparty(), item.description(), item.receiptItem(), item.productId(),
            item.itemName());
    }

    private static void ensurePeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) throw new AppRuntimeException(AppRuntimeExceptionMessages.INVALID_REQUEST);
    }
}
