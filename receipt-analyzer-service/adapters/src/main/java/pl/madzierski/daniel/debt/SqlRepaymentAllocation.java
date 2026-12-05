package pl.madzierski.daniel.debt;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@EqualsAndHashCode
class SqlRepaymentAllocation {

    @Column(name = "debt_id")
    private UUID debtId;
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;
}
