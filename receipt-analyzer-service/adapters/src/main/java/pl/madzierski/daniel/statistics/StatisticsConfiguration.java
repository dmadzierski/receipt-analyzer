package pl.madzierski.daniel.statistics;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.madzierski.daniel.receipt.ReceiptFacade;
import pl.madzierski.daniel.transaction.TransactionFacade;

@Configuration
class StatisticsConfiguration {

    @Bean
    StatisticsFacade statisticsFacade(ReceiptFacade receiptFacade, TransactionFacade transactionFacade) {
        return new StatisticsFacade(receiptFacade, transactionFacade);
    }
}
