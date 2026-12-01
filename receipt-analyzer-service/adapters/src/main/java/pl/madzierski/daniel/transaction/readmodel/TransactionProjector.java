package pl.madzierski.daniel.transaction.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.madzierski.daniel.event.IntegrationEvent;
import pl.madzierski.daniel.readmodel.Projector;
import pl.madzierski.daniel.transaction.event.BankTransactionChanged;
import pl.madzierski.daniel.transaction.event.BankTransactionDeleted;

@Component
@RequiredArgsConstructor
class TransactionProjector implements Projector {

    private final MongoTransactionRepository repository;

    @Override
    public void apply(IntegrationEvent event) {
        switch (event) {
            case BankTransactionChanged changed -> repository.save(MongoTransaction.fromEvent(changed));
            case BankTransactionDeleted deleted -> repository.deleteById(deleted.id());
            default -> {
            }
        }
    }

    @Override
    public void clear() {
        repository.deleteAll();
    }
}
