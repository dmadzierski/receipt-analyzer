package pl.madzierski.daniel.debt.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.madzierski.daniel.debt.event.DebtChanged;
import pl.madzierski.daniel.debt.event.DebtDeleted;
import pl.madzierski.daniel.debt.event.PersonChanged;
import pl.madzierski.daniel.debt.event.PersonDeleted;
import pl.madzierski.daniel.event.IntegrationEvent;
import pl.madzierski.daniel.readmodel.Projector;

@Component
@RequiredArgsConstructor
class DebtProjector implements Projector {

    private final MongoPersonRepository personRepository;
    private final MongoDebtRepository debtRepository;

    @Override
    public void apply(IntegrationEvent event) {
        switch (event) {
            case PersonChanged changed -> personRepository.save(MongoPerson.fromEvent(changed));
            case PersonDeleted deleted -> personRepository.deleteById(deleted.id());
            case DebtChanged changed -> debtRepository.save(MongoDebt.fromEvent(changed));
            case DebtDeleted deleted -> debtRepository.deleteById(deleted.id());
            default -> {
            }
        }
    }

    @Override
    public void clear() {
        personRepository.deleteAll();
        debtRepository.deleteAll();
    }
}
