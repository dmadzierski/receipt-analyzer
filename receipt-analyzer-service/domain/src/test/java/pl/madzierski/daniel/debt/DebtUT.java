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
    void newDebtHasNothingReturned() {
        Debt debt = debt("40.00");

        assertThat(debt.getReturnedAmount()).isEqualByComparingTo("0");
        assertThat(debt.remaining()).isEqualByComparingTo("40.00");
    }

    @Test
    void returnedAmountLowersRemaining() {
        Debt debt = debt("40.00");

        debt.change(new BigDecimal("40.00"), new BigDecimal("15.50"));

        assertThat(debt.remaining()).isEqualByComparingTo("24.50");
    }

    @Test
    void amountMustBePositive() {
        assertThatThrownBy(() -> debt("0"))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.DEBT_AMOUNT_INVALID);
    }

    @Test
    void returnedAmountCannotExceedDebtOrBeNegative() {
        Debt debt = debt("40.00");

        assertThatThrownBy(() -> debt.change(new BigDecimal("40.00"), new BigDecimal("40.01")))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.DEBT_RETURNED_AMOUNT_INVALID);
        assertThatThrownBy(() -> debt.change(new BigDecimal("40.00"), new BigDecimal("-1")))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.DEBT_RETURNED_AMOUNT_INVALID);
    }

    private static Debt debt(String amount) {
        return Debt.create(UUID.randomUUID(), UUID.randomUUID(), new BigDecimal(amount), new UserQuery(UUID.randomUUID()));
    }
}
