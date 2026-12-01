package pl.madzierski.daniel.product_dict.readmodel;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import pl.madzierski.daniel.product_dict.event.ProductDictChanged;
import pl.madzierski.daniel.product_dict.model.ProductDictDto;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Document("product_dicts")
record MongoProductDict(@Id UUID id, long version, String name, List<Alias> aliases, Category category) {

    record Alias(UUID id, String name) {
    }

    record Category(UUID id, String name) {
    }

    static MongoProductDict fromEvent(ProductDictChanged event, Function<UUID, String> categoryName) {
        return new MongoProductDict(event.id(), event.version(), event.name(),
            event.aliases().stream().map(alias -> new Alias(alias.id(), alias.name())).toList(),
            event.categoryId() == null ? null : new Category(event.categoryId(), categoryName.apply(event.categoryId())));
    }

    UUID categoryId() {
        return category == null ? null : category.id();
    }

    ProductDictDto toDto() {
        return new ProductDictDto(id, version, name,
            category == null || category.name() == null ? null : new ProductDictDto.Category(category.id(), category.name()),
            aliases.stream()
                .map(alias -> new ProductDictDto.Alias(alias.id(), alias.name()))
                .toList());
    }
}
