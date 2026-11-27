package pl.madzierski.daniel.statistics;

import lombok.AllArgsConstructor;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.receipt.ReceiptFacade;
import pl.madzierski.daniel.statistics.model.GetCategoryStatisticsResponse;
import pl.madzierski.daniel.statistics.model.GetProductStatisticsResponse;
import pl.madzierski.daniel.transaction.TransactionFacade;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;

@AllArgsConstructor
public class StatisticsFacade {

    private final ReceiptFacade receiptFacade;
    private final TransactionFacade transactionFacade;

    GetProductStatisticsResponse getProductStatistics(AuthenticatedUser user, Collection<UUID> walletIds, LocalDate from, LocalDate to) {
        ensurePeriod(from, to);
        return new GetProductStatisticsResponse(receiptFacade.findPreferredPurchases(user, walletIds, from.atStartOfDay(),
            to.plusDays(1).atStartOfDay()));
    }

    GetCategoryStatisticsResponse getCategoryStatistics(AuthenticatedUser user, Collection<UUID> walletIds, LocalDate from, LocalDate to) {
        ensurePeriod(from, to);
        return new GetCategoryStatisticsResponse(transactionFacade.findCategorySpending(user, walletIds, from, to.plusDays(1)));
    }

    private static void ensurePeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) throw new AppRuntimeException(AppRuntimeExceptionMessages.INVALID_REQUEST);
    }
}
