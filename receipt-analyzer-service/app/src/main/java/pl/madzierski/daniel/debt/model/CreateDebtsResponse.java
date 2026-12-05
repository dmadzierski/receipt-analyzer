package pl.madzierski.daniel.debt.model;

import java.util.List;
import java.util.UUID;

public record CreateDebtsResponse(List<UUID> ids) {
}
