package pl.madzierski.daniel.debt;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pl.madzierski.daniel.common.entity.VersionedEntity;
import pl.madzierski.daniel.debt.model.RepaymentAllocation;
import pl.madzierski.daniel.debt.model.RepaymentKind;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "repayment")
@Setter(AccessLevel.PRIVATE)
class SqlRepayment extends VersionedEntity {

    @Column(name = "owner_id")
    private UUID ownerId;
    @Column(name = "wallet_id")
    private UUID walletId;
    @Column(name = "person_id")
    private UUID personId;
    @Column(name = "repayment_date")
    private LocalDate date;
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private RepaymentKind kind;
    private String description;
    @Column(name = "category_id")
    private UUID categoryId;
    @Column(name = "transaction_id")
    private UUID transactionId;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "repayment_allocation", joinColumns = @JoinColumn(name = "repayment_id"))
    private List<SqlRepaymentAllocation> allocations = new ArrayList<>();

    static SqlRepayment fromRepayment(Repayment repayment) {
        SqlRepayment sql = new SqlRepayment();
        sql.setId(repayment.getId());
        sql.setVersion(repayment.getVersion());
        sql.setCreatedDate(repayment.getCreatedDate());
        sql.setModifiedDate(repayment.getModifiedDate());
        sql.setOwnerId(repayment.getOwner().id());
        sql.setWalletId(repayment.getWalletId());
        sql.setPersonId(repayment.getPersonId());
        sql.setDate(repayment.getDate());
        sql.setAmount(repayment.getAmount());
        sql.setKind(repayment.getKind());
        sql.setDescription(repayment.getDescription());
        sql.setCategoryId(repayment.getCategoryId());
        sql.setTransactionId(repayment.getTransactionId());
        sql.setAllocations(new ArrayList<>(repayment.getAllocations().stream()
            .map(allocation -> new SqlRepaymentAllocation(allocation.debtId(), allocation.amount()))
            .toList()));
        return sql;
    }

    Repayment toRepayment() {
        return Repayment.restore(id, version, createdDate, modifiedDate, new UserQuery(ownerId), walletId, personId, date, amount, kind,
            description, categoryId, transactionId,
            allocations.stream().map(allocation -> new RepaymentAllocation(allocation.getDebtId(), allocation.getAmount())).toList());
    }
}
