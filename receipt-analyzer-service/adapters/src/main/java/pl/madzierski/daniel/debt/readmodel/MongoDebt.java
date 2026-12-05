package pl.madzierski.daniel.debt.readmodel;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import pl.madzierski.daniel.debt.event.DebtChanged;
import pl.madzierski.daniel.debt.model.DebtDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Document("debts")
record MongoDebt(@Id UUID id, long version, @Indexed UUID ownerId, UUID personId, @Indexed UUID transactionId, BigDecimal amount,
                 BigDecimal returnedAmount, LocalDateTime createdDate) {

    static MongoDebt fromEvent(DebtChanged event) {
        return new MongoDebt(event.id(), event.version(), event.ownerId(), event.personId(), event.transactionId(), event.amount(),
            event.returnedAmount(), event.createdDate());
    }

    DebtDto toDto() {
        return new DebtDto(id, version, personId, transactionId, amount, returnedAmount, createdDate);
    }
}
