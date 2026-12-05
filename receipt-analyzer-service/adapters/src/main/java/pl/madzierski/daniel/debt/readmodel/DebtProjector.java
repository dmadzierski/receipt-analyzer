package pl.madzierski.daniel.debt.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.madzierski.daniel.debt.event.DebtChanged;
import pl.madzierski.daniel.debt.event.DebtDeleted;
import pl.madzierski.daniel.debt.event.PersonChanged;
import pl.madzierski.daniel.debt.event.PersonDeleted;
import pl.madzierski.daniel.debt.event.RepaymentChanged;
import pl.madzierski.daniel.debt.event.RepaymentDeleted;
import pl.madzierski.daniel.event.IntegrationEvent;
import pl.madzierski.daniel.readmodel.Projector;

@Component
@RequiredArgsConstructor
class DebtProjector implements Projector {

    private final MongoPersonRepository personRepository;
    private final MongoDebtRepository debtRepository;
    private final MongoRepaymentRepository repaymentRepository;

    @Override
    public void apply(IntegrationEvent event) {
        switch (event) {
            case PersonChanged changed -> personRepository.save(MongoPerson.fromEvent(changed));
            case PersonDeleted deleted -> personRepository.deleteById(deleted.id());
            case DebtChanged changed -> debtRepository.save(MongoDebt.fromEvent(changed));
            case DebtDeleted deleted -> debtRepository.deleteById(deleted.id());
            case RepaymentChanged changed -> repaymentRepository.save(MongoRepayment.fromEvent(changed));
            case RepaymentDeleted deleted -> repaymentRepository.deleteById(deleted.id());
            default -> {
            }
        }
    }

    @Override
    public void clear() {
        personRepository.deleteAll();
        debtRepository.deleteAll();
        repaymentRepository.deleteAll();
    }
}
