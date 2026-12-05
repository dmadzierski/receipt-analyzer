package pl.madzierski.daniel.debt.readmodel;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import pl.madzierski.daniel.debt.event.RepaymentChanged;
import pl.madzierski.daniel.debt.model.RepaymentAllocation;
import pl.madzierski.daniel.debt.model.RepaymentDto;
import pl.madzierski.daniel.debt.model.RepaymentKind;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Document("repayments")
record MongoRepayment(@Id UUID id, long version, @Indexed UUID ownerId, @Indexed UUID walletId, UUID personId, LocalDate date,
                      BigDecimal amount, String kind, String description, UUID categoryId, UUID transactionId,
                      List<Allocation> allocations) {

    record Allocation(UUID debtId, BigDecimal amount) {
    }

    static MongoRepayment fromEvent(RepaymentChanged event) {
        return new MongoRepayment(event.id(), event.version(), event.ownerId(), event.walletId(), event.personId(), event.date(),
            event.amount(), event.kind(), event.description(), event.categoryId(), event.transactionId(),
            event.allocations().stream().map(allocation -> new Allocation(allocation.debtId(), allocation.amount())).toList());
    }

    RepaymentDto toDto() {
        return new RepaymentDto(id, version, walletId, personId, date, amount, RepaymentKind.valueOf(kind), description, categoryId,
            transactionId, allocations.stream().map(allocation -> new RepaymentAllocation(allocation.debtId(), allocation.amount())).toList());
    }
}
