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
record MongoDebt(@Id UUID id, long version, @Indexed UUID ownerId, @Indexed UUID walletId, UUID personId, @Indexed UUID transactionId,
                 BigDecimal amount, LocalDateTime createdDate) {

    static MongoDebt fromEvent(DebtChanged event) {
        return new MongoDebt(event.id(), event.version(), event.ownerId(), event.walletId(), event.personId(), event.transactionId(),
            event.amount(), event.createdDate());
    }

    DebtDto toDto() {
        return new DebtDto(id, version, walletId, personId, transactionId, amount, createdDate);
    }
}
