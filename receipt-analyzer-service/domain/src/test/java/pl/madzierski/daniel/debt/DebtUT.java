package pl.madzierski.daniel.debt;

import org.junit.jupiter.api.Test;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DebtUT {

    @Test
    void amountCanBeChanged() {
        Debt debt = debt("40.00");

        debt.changeAmount(new BigDecimal("35.00"), new BigDecimal("10.00"));

        assertThat(debt.getAmount()).isEqualByComparingTo("35.00");
    }

    @Test
    void amountMustBePositive() {
        assertThatThrownBy(() -> debt("0"))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.DEBT_AMOUNT_INVALID);
        assertThatThrownBy(() -> debt("10.00").changeAmount(new BigDecimal("-1"), BigDecimal.ZERO))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.DEBT_AMOUNT_INVALID);
    }

    @Test
    void amountCannotDropBelowWhatHasBeenReturned() {
        Debt debt = debt("40.00");

        assertThat(debt.canChangeAmountTo(new BigDecimal("15.00"), new BigDecimal("15.00"))).isTrue();
        assertThat(debt.canChangeAmountTo(new BigDecimal("14.99"), new BigDecimal("15.00"))).isFalse();
        assertThatThrownBy(() -> debt.changeAmount(new BigDecimal("10.00"), new BigDecimal("15.00")))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.DEBT_AMOUNT_INVALID);
    }

    @Test
    void allocationCanTakeAtMostWhatRemains() {
        Debt debt = debt("40.00");

        assertThat(debt.remaining(new BigDecimal("15.00"))).isEqualByComparingTo("25.00");
        assertThat(debt.canTake(new BigDecimal("25.00"), new BigDecimal("15.00"))).isTrue();
        assertThat(debt.canTake(new BigDecimal("25.01"), new BigDecimal("15.00"))).isFalse();
    }

    @Test
    void debtsOfTransactionMustFitInTheExpense() {
        assertThat(Debt.fitInExpense(new BigDecimal("120.00"), new BigDecimal("-120.00"))).isTrue();
        assertThat(Debt.fitInExpense(new BigDecimal("120.01"), new BigDecimal("-120.00"))).isFalse();
    }

    private static Debt debt(String amount) {
        return Debt.create(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new BigDecimal(amount), new UserQuery(UUID.randomUUID()));
    }
}
