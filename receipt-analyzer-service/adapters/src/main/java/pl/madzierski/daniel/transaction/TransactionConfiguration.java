package pl.madzierski.daniel.transaction;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.madzierski.daniel.product_dict.ProductDictFacade;
import pl.madzierski.daniel.receipt.ReceiptFacade;
import pl.madzierski.daniel.transaction.impl.AliorCsvParser;
import pl.madzierski.daniel.wallet.WalletFacade;
import pl.madzierski.daniel.wallet.WalletQueryRepository;

import java.util.List;

@Configuration
class TransactionConfiguration {

    @Bean
    AliorCsvParser aliorCsvParser() {
        return new AliorCsvParser();
    }

    @Bean
    TransactionFacade transactionFacade(BankTransactionRepository transactionRepository,
                                        TransactionQueryRepository transactionQueryRepository,
                                        List<BankStatementParser> parsers,
                                        WalletFacade walletFacade,
                                        WalletQueryRepository walletQueryRepository,
                                        ReceiptFacade receiptFacade,
                                        ProductDictFacade productDictFacade,
                                        List<TransactionUsage> transactionUsages) {
        return new TransactionFacade(transactionRepository, transactionQueryRepository, parsers, walletFacade,
            walletQueryRepository, receiptFacade, productDictFacade, transactionUsages);
    }

    @Bean
    TransactionCategoryUsage transactionCategoryUsage(BankTransactionRepository transactionRepository) {
        return new TransactionCategoryUsage(transactionRepository);
    }

    @Bean
    TransactionReceiptLinks transactionReceiptLinks(BankTransactionRepository transactionRepository) {
        return new TransactionReceiptLinks(transactionRepository);
    }
}
