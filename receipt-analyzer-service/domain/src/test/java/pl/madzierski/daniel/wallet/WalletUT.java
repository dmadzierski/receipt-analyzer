package pl.madzierski.daniel.wallet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletUT {

    @Test
    void createdWalletHasTrimmedNameAndOwner() {
        UserQuery owner = new UserQuery(UUID.randomUUID());

        Wallet wallet = Wallet.create("  Home ", owner);

        assertThat(wallet.getId()).isNull();
        assertThat(wallet.getName()).isEqualTo("Home");
        assertThat(wallet.getOwner()).isEqualTo(owner);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void walletNeedsName(String name) {
        assertThatThrownBy(() -> Wallet.create(name, new UserQuery(UUID.randomUUID())))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.BLANK_NAME);
    }

    @Test
    void renameTrimsNewName() {
        Wallet wallet = Wallet.create("Home", new UserQuery(UUID.randomUUID()));

        wallet.rename("  Savings ");

        assertThat(wallet.getName()).isEqualTo("Savings");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void renameNeedsName(String name) {
        Wallet wallet = Wallet.create("Home", new UserQuery(UUID.randomUUID()));

        assertThatThrownBy(() -> wallet.rename(name))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.BLANK_NAME);
    }

    @Test
    void newWalletHasZeroBalance() {
        assertThat(Wallet.create("Home", new UserQuery(UUID.randomUUID())).getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void balanceCanBeSetAndChangedByAmounts() {
        Wallet wallet = Wallet.create("Home", new UserQuery(UUID.randomUUID()));

        wallet.setBalance(new BigDecimal("100.00"));
        wallet.changeBalance(new BigDecimal("-30.50"));
        wallet.changeBalance(new BigDecimal("5.25"));

        assertThat(wallet.getBalance()).isEqualByComparingTo("74.75");
    }

    @Test
    void balanceIsRequired() {
        Wallet wallet = Wallet.create("Home", new UserQuery(UUID.randomUUID()));

        assertThatThrownBy(() -> wallet.setBalance(null))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.BALANCE_REQUIRED);
        assertThatThrownBy(() -> wallet.changeBalance(null))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.BALANCE_REQUIRED);
    }
}
