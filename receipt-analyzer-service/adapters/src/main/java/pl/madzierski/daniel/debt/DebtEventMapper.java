package pl.madzierski.daniel.debt;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import pl.madzierski.daniel.debt.event.DebtChanged;
import pl.madzierski.daniel.debt.event.PersonChanged;
import pl.madzierski.daniel.debt.event.RepaymentChanged;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class DebtEventMapper {

    static PersonChanged changed(Person person) {
        return new PersonChanged(person.getId(), person.getVersion(), person.getOwner().id(), person.getName(), person.getCreatedDate());
    }

    static DebtChanged changed(Debt debt) {
        return new DebtChanged(debt.getId(), debt.getVersion(), debt.getOwner().id(), debt.getWalletId(), debt.getPersonId(),
            debt.getTransactionId(), debt.getAmount(), debt.getCreatedDate());
    }

    static RepaymentChanged changed(Repayment repayment) {
        return new RepaymentChanged(repayment.getId(), repayment.getVersion(), repayment.getOwner().id(), repayment.getWalletId(),
            repayment.getPersonId(), repayment.getDate(), repayment.getAmount(), repayment.getKind().name(), repayment.getDescription(),
            repayment.getCategoryId(), repayment.getTransactionId(),
            repayment.getAllocations().stream().map(allocation -> new RepaymentChanged.Allocation(allocation.debtId(), allocation.amount())).toList(),
            repayment.getCreatedDate());
    }
}
