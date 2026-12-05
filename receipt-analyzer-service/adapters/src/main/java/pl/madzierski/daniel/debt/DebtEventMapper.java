package pl.madzierski.daniel.debt;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import pl.madzierski.daniel.debt.event.DebtChanged;
import pl.madzierski.daniel.debt.event.PersonChanged;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class DebtEventMapper {

    static PersonChanged changed(Person person) {
        return new PersonChanged(person.getId(), person.getVersion(), person.getOwner().id(), person.getName(), person.getCreatedDate());
    }

    static DebtChanged changed(Debt debt) {
        return new DebtChanged(debt.getId(), debt.getVersion(), debt.getOwner().id(), debt.getPersonId(), debt.getTransactionId(),
            debt.getAmount(), debt.getReturnedAmount(), debt.getCreatedDate());
    }
}
