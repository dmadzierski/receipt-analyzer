package pl.madzierski.daniel.debt;

import lombok.AllArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.debt.event.PersonDeleted;
import pl.madzierski.daniel.event.EventPublisher;
import pl.madzierski.daniel.user.model.UserQuery;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

interface SqlPersonRepository extends JpaRepository<SqlPerson, UUID> {
    Optional<SqlPerson> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("SELECT COUNT(p) FROM SqlPerson p WHERE p.id IN (:ids) AND p.ownerId = :ownerId")
    long countAccessible(Collection<UUID> ids, UUID ownerId);

    @Query("SELECT COUNT(p) > 0 FROM SqlPerson p WHERE p.ownerId = :ownerId AND LOWER(p.name) = LOWER(:name)")
    boolean existsByName(String name, UUID ownerId);
}

@Repository
@AllArgsConstructor
class PersonRepositoryImpl implements PersonRepository {

    private final SqlPersonRepository repository;
    private final EventPublisher eventPublisher;

    @Override
    public Person save(Person person) {
        SqlPerson saved = repository.save(SqlPerson.fromPerson(person));
        eventPublisher.publishLatest(saved.getId(), () -> DebtEventMapper.changed(saved.toPerson()));
        return saved.toPerson();
    }

    @Override
    public Optional<Person> findAccessible(UUID personId, UserQuery user) {
        return repository.findByIdAndOwnerId(personId, user.id()).map(SqlPerson::toPerson);
    }

    @Override
    public boolean allAccessible(Collection<UUID> personIds, UserQuery user) {
        return repository.countAccessible(personIds, user.id()) == personIds.size();
    }

    @Override
    public boolean existsByName(String name, UserQuery user) {
        return repository.existsByName(name, user.id());
    }

    @Override
    public void deleteById(UUID personId) {
        repository.deleteById(personId);
        eventPublisher.publish(new PersonDeleted(personId));
    }
}
