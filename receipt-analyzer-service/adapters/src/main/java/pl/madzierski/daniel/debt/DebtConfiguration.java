package pl.madzierski.daniel.debt;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.madzierski.daniel.product_dict.ProductDictFacade;
import pl.madzierski.daniel.transaction.TransactionFacade;
import pl.madzierski.daniel.wallet.WalletFacade;

@Configuration
class DebtConfiguration {

    @Bean
    DebtFacade debtFacade(PersonRepository personRepository, DebtRepository debtRepository, RepaymentRepository repaymentRepository,
                          PersonQueryRepository personQueryRepository, DebtQueryRepository debtQueryRepository,
                          RepaymentQueryRepository repaymentQueryRepository, TransactionFacade transactionFacade, WalletFacade walletFacade,
                          ProductDictFacade productDictFacade) {
        return new DebtFacade(personRepository, debtRepository, repaymentRepository, personQueryRepository, debtQueryRepository,
            repaymentQueryRepository, transactionFacade, walletFacade, productDictFacade);
    }

    @Bean
    DebtTransactionUsage debtTransactionUsage(DebtRepository debtRepository, RepaymentRepository repaymentRepository) {
        return new DebtTransactionUsage(debtRepository, repaymentRepository);
    }
}
