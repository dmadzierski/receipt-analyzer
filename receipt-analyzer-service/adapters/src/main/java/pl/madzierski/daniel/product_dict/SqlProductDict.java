package pl.madzierski.daniel.product_dict;

import jakarta.persistence.*;
import lombok.*;
import pl.madzierski.daniel.common.entity.VersionedEntity;

import java.util.HashSet;
import java.util.Set;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter(AccessLevel.PRIVATE)
@Entity
@Table(name = "product")
@EqualsAndHashCode(callSuper = true, exclude = {"category", "aliases"})
class SqlProductDict extends VersionedEntity {

    @Column(nullable = false, unique = true)
    private String name;
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private SqlProductCategory category;
    @Getter(AccessLevel.NONE)
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private final Set<SqlProductAlias> aliases = new HashSet<>();

    static SqlProductDict fromProductDict(ProductDict productDict) {
        SqlProductDict sqlProductDict = new SqlProductDict();
        sqlProductDict.setId(productDict.getId());
        sqlProductDict.setVersion(productDict.getVersion());
        sqlProductDict.setName(productDict.getName());
        sqlProductDict.setCreatedDate(productDict.getCreatedDate());
        sqlProductDict.setModifiedDate(productDict.getModifiedDate());
        sqlProductDict.aliases.addAll(productDict.getAliases()
            .stream()
            .map(SqlProductAlias::fromProductAlias)
            .toList());
        if (productDict.getCategory() != null)
            sqlProductDict.setCategory(SqlProductCategory.fromProductCategory(productDict.getCategory()));
        return sqlProductDict;
    }

    ProductDict toProductDict() {
        return ProductDict.restore(id, version, createdDate, modifiedDate, name,
            aliases.stream().map(SqlProductAlias::toProductAlias).toList(),
            category == null ? null : category.toProductCategory());
    }

}
