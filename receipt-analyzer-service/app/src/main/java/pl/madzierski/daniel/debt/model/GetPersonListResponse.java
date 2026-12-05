package pl.madzierski.daniel.debt.model;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record GetPersonListResponse(List<Person> items) {

    public GetPersonListResponse(Collection<PersonDto> persons) {
        this(persons.stream()
            .map(person -> new Person(person.id(), person.name()))
            .sorted(Comparator.comparing(Person::name, String.CASE_INSENSITIVE_ORDER))
            .toList());
    }

    public record Person(UUID id, String name) {
    }
}
