package pl.madzierski.daniel.debt;

import pl.madzierski.daniel.debt.model.PersonDto;

import java.util.List;
import java.util.UUID;

public interface PersonQueryRepository {
    List<PersonDto> findAllByOwner(UUID ownerId);
}
