package pl.madzierski.daniel.product_dict;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.product_dict.event.ProductCategoryChanged;
import pl.madzierski.daniel.product_dict.event.ProductDictChanged;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductDictProjectorIT extends IntegrationTest {

    @Autowired
    private ProductDictQueryRepository productDictQueryRepository;

    @Test
    void renamedCategoryIsShownInAllItsProducts() {
        UUID dairy = UUID.randomUUID();
        UUID chemistry = UUID.randomUUID();
        UUID milk = UUID.randomUUID();
        UUID cheese = UUID.randomUUID();
        UUID soap = UUID.randomUUID();
        readModelProjector.project(new ProductCategoryChanged(dairy, 1, "Nabiał"));
        readModelProjector.project(new ProductCategoryChanged(chemistry, 1, "Chemia"));
        readModelProjector.project(new ProductDictChanged(milk, 1, "Mleko", List.of(), dairy));
        readModelProjector.project(new ProductDictChanged(cheese, 1, "Ser", List.of(), dairy));
        readModelProjector.project(new ProductDictChanged(soap, 1, "Mydło", List.of(), chemistry));

        readModelProjector.project(new ProductCategoryChanged(dairy, 2, "Produkty mleczne"));

        assertThat(categoryNameByProduct()).containsOnly(
            Map.entry(milk, "Produkty mleczne"),
            Map.entry(cheese, "Produkty mleczne"),
            Map.entry(soap, "Chemia"));
    }

    @Test
    void productProjectedBeforeItsCategoryGetsCategoryNameWhenCategoryArrives() {
        UUID dairy = UUID.randomUUID();
        UUID milk = UUID.randomUUID();
        readModelProjector.project(new ProductDictChanged(milk, 1, "Mleko", List.of(), dairy));
        assertThat(categoryNameByProduct()).containsOnly(Map.entry(milk, "-"));

        readModelProjector.project(new ProductCategoryChanged(dairy, 1, "Nabiał"));

        assertThat(categoryNameByProduct()).containsOnly(Map.entry(milk, "Nabiał"));
    }

    private Map<UUID, String> categoryNameByProduct() {
        Map<UUID, String> names = new HashMap<>();
        productDictQueryRepository.findAllWithCategoryAndAliases()
            .forEach(product -> names.put(product.id(), product.category() == null ? "-" : product.category().name()));
        return names;
    }
}
