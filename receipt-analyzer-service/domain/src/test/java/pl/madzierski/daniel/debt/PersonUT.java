package pl.madzierski.daniel.debt;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.user.model.UserQuery;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PersonUT {

    @Test
    void createdPersonHasTrimmedName() {
        assertThat(Person.create("  Kasia ", new UserQuery(UUID.randomUUID())).getName()).isEqualTo("Kasia");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void personNeedsName(String name) {
        assertThatThrownBy(() -> Person.create(name, new UserQuery(UUID.randomUUID())))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.BLANK_NAME);
    }
}
