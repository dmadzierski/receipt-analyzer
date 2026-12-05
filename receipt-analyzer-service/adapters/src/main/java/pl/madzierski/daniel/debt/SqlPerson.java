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

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "person")
@Setter(AccessLevel.PRIVATE)
class SqlPerson extends VersionedEntity {

    @Column(name = "owner_id")
    private UUID ownerId;
    private String name;

    static SqlPerson fromPerson(Person person) {
        SqlPerson sql = new SqlPerson();
        sql.setId(person.getId());
        sql.setVersion(person.getVersion());
        sql.setCreatedDate(person.getCreatedDate());
        sql.setModifiedDate(person.getModifiedDate());
        sql.setOwnerId(person.getOwner().id());
        sql.setName(person.getName());
        return sql;
    }

    Person toPerson() {
        return Person.restore(id, version, createdDate, modifiedDate, name, new UserQuery(ownerId));
    }
}
