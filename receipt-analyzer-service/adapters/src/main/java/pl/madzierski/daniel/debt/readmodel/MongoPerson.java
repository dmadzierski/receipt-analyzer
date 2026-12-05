package pl.madzierski.daniel.debt.readmodel;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import pl.madzierski.daniel.debt.event.PersonChanged;
import pl.madzierski.daniel.debt.model.PersonDto;

import java.util.UUID;

@Document("persons")
record MongoPerson(@Id UUID id, long version, @Indexed UUID ownerId, String name) {

    static MongoPerson fromEvent(PersonChanged event) {
        return new MongoPerson(event.id(), event.version(), event.ownerId(), event.name());
    }

    PersonDto toDto() {
        return new PersonDto(id, version, name);
    }
}
