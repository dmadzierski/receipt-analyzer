package pl.madzierski.daniel.debt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pl.madzierski.daniel.common.entity.VersionedEntity;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "debt")
@Setter(AccessLevel.PRIVATE)
class SqlDebt extends VersionedEntity {

    @Column(name = "owner_id")
    private UUID ownerId;
    @Column(name = "person_id")
    private UUID personId;
    @Column(name = "transaction_id")
    private UUID transactionId;
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;
    @Column(precision = 14, scale = 2)
    private BigDecimal returnedAmount;

    static SqlDebt fromDebt(Debt debt) {
        SqlDebt sql = new SqlDebt();
        sql.setId(debt.getId());
        sql.setVersion(debt.getVersion());
        sql.setCreatedDate(debt.getCreatedDate());
        sql.setModifiedDate(debt.getModifiedDate());
        sql.setOwnerId(debt.getOwner().id());
        sql.setPersonId(debt.getPersonId());
        sql.setTransactionId(debt.getTransactionId());
        sql.setAmount(debt.getAmount());
        sql.setReturnedAmount(debt.getReturnedAmount());
        return sql;
    }

    Debt toDebt() {
        return Debt.restore(id, version, createdDate, modifiedDate, new UserQuery(ownerId), personId, transactionId, amount, returnedAmount);
    }
}
