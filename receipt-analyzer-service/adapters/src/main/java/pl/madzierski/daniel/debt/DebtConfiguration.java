package pl.madzierski.daniel.debt;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.madzierski.daniel.transaction.TransactionFacade;

@Configuration
class DebtConfiguration {

    @Bean
    DebtFacade debtFacade(PersonRepository personRepository, DebtRepository debtRepository, PersonQueryRepository personQueryRepository,
                          DebtQueryRepository debtQueryRepository, TransactionFacade transactionFacade) {
        return new DebtFacade(personRepository, debtRepository, personQueryRepository, debtQueryRepository, transactionFacade);
    }

    @Bean
    DebtTransactionUsage debtTransactionUsage(DebtRepository debtRepository) {
        return new DebtTransactionUsage(debtRepository);
    }
}
