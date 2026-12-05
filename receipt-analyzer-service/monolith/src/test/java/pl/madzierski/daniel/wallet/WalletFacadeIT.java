package pl.madzierski.daniel.wallet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.user.model.AuthenticatedUser;
import pl.madzierski.daniel.wallet.model.CreateWalletRequest;
import pl.madzierski.daniel.wallet.model.GetWalletDetailsResponse;
import pl.madzierski.daniel.wallet.model.GetWalletListResponse;
import pl.madzierski.daniel.wallet.model.UpdateWalletBalanceRequest;
import pl.madzierski.daniel.wallet.model.UpdateWalletRequest;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class WalletFacadeIT extends IntegrationTest {

    @Autowired
    private WalletFacade walletFacade;

    @Test
    void listsOnlyWalletsOfCurrentUser() {
        AuthenticatedUser anna = new AuthenticatedUser(createUser("anna"));
        UUID otherUserId = createUser("bartek");
        createWallet(otherUserId, "Bartek's wallet");

        UUID walletId = walletFacade.addWallet(anna, new CreateWalletRequest("Home")).id();
        flush();

        assertThat(walletFacade.getWallets(anna).items())
            .extracting(GetWalletListResponse.GetWalletListResponseItem::id, GetWalletListResponse.GetWalletListResponseItem::name)
            .containsExactly(tuple(walletId, "Home"));
    }

    @Test
    void walletDetailsReturnNameOfOwnWallet() {
        UUID annaId = createUser("anna");
        UUID walletId = createWallet(annaId, "Home");
        flush();

        GetWalletDetailsResponse details = walletFacade.getWalletDetails(new AuthenticatedUser(annaId), walletId);

        assertThat(details.id()).isEqualTo(walletId);
        assertThat(details.name()).isEqualTo("Home");
    }

    @Test
    void otherUsersWalletIsReportedAsUnknown() {
        UUID walletId = createWallet(createUser("anna"), "Home");
        insertReceipt(walletId, null, "Anna's receipt");
        AuthenticatedUser bartek = new AuthenticatedUser(createUser("bartek"));
        flush();

        assertError(() -> walletFacade.getWalletDetails(bartek, walletId), AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
        assertThat(walletFacade.getWallets(bartek).items()).isEmpty();
    }

    @Test
    void newWalletStartsWithZeroBalanceThatCanBeSet() {
        AuthenticatedUser anna = new AuthenticatedUser(createUser("anna"));
        UUID walletId = walletFacade.addWallet(anna, new CreateWalletRequest("Home")).id();
        flush();
        GetWalletDetailsResponse created = walletFacade.getWalletDetails(anna, walletId);
        assertThat(created.balance()).isEqualByComparingTo("0");

        walletFacade.updateBalance(anna, walletId, new UpdateWalletBalanceRequest(new BigDecimal("1234.56"), created.version()));
        flush();

        assertThat(walletFacade.getWalletDetails(anna, walletId).balance()).isEqualByComparingTo("1234.56");
        assertThat(walletFacade.getWallets(anna).items())
            .extracting(GetWalletListResponse.GetWalletListResponseItem::balance)
            .usingElementComparator(BigDecimal::compareTo)
            .containsExactly(new BigDecimal("1234.56"));
    }

    @Test
    void renamesOwnWalletAndRejectsStaleVersionAndOtherUsers() {
        UUID annaId = createUser("anna");
        AuthenticatedUser anna = new AuthenticatedUser(annaId);
        UUID walletId = createWallet(annaId, "Home");
        long version = version("wallet", walletId);

        walletFacade.updateWallet(anna, walletId, new UpdateWalletRequest(" Savings ", version));
        flush();

        assertThat(walletFacade.getWalletDetails(anna, walletId).name()).isEqualTo("Savings");
        assertError(() -> walletFacade.updateWallet(anna, walletId, new UpdateWalletRequest("Old", version)),
            AppRuntimeExceptionMessages.VERSION_CONFLICT);
        AuthenticatedUser bartek = new AuthenticatedUser(createUser("bartek"));
        assertError(() -> walletFacade.updateWallet(bartek, walletId, new UpdateWalletRequest("Mine", version("wallet", walletId))),
            AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
    }

    @Test
    void settingBalanceFromStaleVersionIsRejected() {
        UUID annaId = createUser("anna");
        UUID walletId = createWallet(annaId, "Home");
        long staleVersion = version("wallet", walletId);
        walletFacade.updateBalance(new AuthenticatedUser(annaId), walletId, new UpdateWalletBalanceRequest(BigDecimal.TEN, staleVersion));
        flush();

        assertError(() -> walletFacade.updateBalance(new AuthenticatedUser(annaId), walletId,
            new UpdateWalletBalanceRequest(BigDecimal.ONE, staleVersion)), AppRuntimeExceptionMessages.VERSION_CONFLICT);
    }

    @Test
    void zeroBalanceChangeLeavesWalletUntouched() {
        UUID walletId = createWallet(createUser("anna"), "Home");
        long version = version("wallet", walletId);

        walletFacade.changeBalance(walletId, BigDecimal.ZERO);
        flush();
        assertThat(version("wallet", walletId)).isEqualTo(version);

        walletFacade.changeBalance(walletId, new BigDecimal("12.50"));
        flush();
        assertThat(version("wallet", walletId)).isGreaterThan(version);
    }

    @Test
    void balanceOfSomeoneElsesWalletCannotBeSet() {
        UUID walletId = createWallet(createUser("anna"), "Home");
        AuthenticatedUser bartek = new AuthenticatedUser(createUser("bartek"));

        assertError(() -> walletFacade.updateBalance(bartek, walletId, new UpdateWalletBalanceRequest(BigDecimal.ONE, 0L)),
            AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
    }

    @Test
    void unknownWalletFails() {
        assertError(() -> walletFacade.getWalletDetails(new AuthenticatedUser(UNKNOWN_ID), UNKNOWN_ID), AppRuntimeExceptionMessages.WALLET_NOT_FOUND);
    }
}
