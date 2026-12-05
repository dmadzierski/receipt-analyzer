package pl.madzierski.daniel.debt.model;

import java.math.BigDecimal;
import java.util.UUID;

public record RepaymentAllocation(UUID debtId, BigDecimal amount) {
}
