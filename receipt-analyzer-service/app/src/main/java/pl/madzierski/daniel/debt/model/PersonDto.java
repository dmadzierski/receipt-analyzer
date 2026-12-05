package pl.madzierski.daniel.debt.model;

import java.util.UUID;

public record PersonDto(UUID id, long version, String name) {
}
