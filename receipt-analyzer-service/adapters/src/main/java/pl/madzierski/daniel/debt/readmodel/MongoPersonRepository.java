package pl.madzierski.daniel.debt.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.debt.PersonQueryRepository;
import pl.madzierski.daniel.debt.model.PersonDto;

import java.util.List;
import java.util.UUID;

interface MongoPersonRepository extends MongoRepository<MongoPerson, UUID> {
    List<MongoPerson> findAllByOwnerId(UUID ownerId);
}

@Repository
@RequiredArgsConstructor
class PersonQueryRepositoryImpl implements PersonQueryRepository {

    private final MongoPersonRepository repository;

    @Override
    public List<PersonDto> findAllByOwner(UUID ownerId) {
        return repository.findAllByOwnerId(ownerId).stream().map(MongoPerson::toDto).toList();
    }
}
