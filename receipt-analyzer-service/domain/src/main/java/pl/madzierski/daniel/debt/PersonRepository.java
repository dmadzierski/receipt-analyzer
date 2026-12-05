package pl.madzierski.daniel.debt;

import pl.madzierski.daniel.user.model.UserQuery;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

interface PersonRepository {
    Person save(Person person);

    Optional<Person> findAccessible(UUID personId, UserQuery user);

    boolean allAccessible(Collection<UUID> personIds, UserQuery user);

    boolean existsByName(String name, UserQuery user);

    void deleteById(UUID personId);
}
