package pl.madzierski.daniel.wallet;

import lombok.AllArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.user.model.AuthenticatedUser;
import pl.madzierski.daniel.wallet.model.*;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@AllArgsConstructor
public class WalletFacade {

    private final WalletRepository walletRepository;
    private final WalletQueryRepository walletQueryRepository;

    @Transactional
    CreateWalletResponse addWallet(AuthenticatedUser user, CreateWalletRequest request) {
        return new CreateWalletResponse(walletRepository.save(Wallet.create(request.name(), user.toUserQuery())).getId());
    }

    GetWalletListResponse getWallets(AuthenticatedUser user) {
        return new GetWalletListResponse(walletQueryRepository.findAllByUser(user.id()));
    }

    public boolean isAccessible(AuthenticatedUser user, UUID walletId) {
        return walletRepository.isAccessible(walletId, user.toUserQuery());
    }

    GetWalletDetailsResponse getWalletDetails(AuthenticatedUser user, UUID walletId) {
        WalletDto walletDetails = walletQueryRepository.getWalletDetails(walletId, user.id())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.WALLET_NOT_FOUND));
        return new GetWalletDetailsResponse(walletDetails);
    }

    @Transactional
    UpdateWalletResponse updateWallet(AuthenticatedUser user, UUID walletId, UpdateWalletRequest request) {
        Wallet wallet = findForEdit(user, walletId, request.version());
        wallet.rename(request.name());
        return new UpdateWalletResponse(walletRepository.save(wallet).getId());
    }

    @Transactional
    UpdateWalletBalanceResponse updateBalance(AuthenticatedUser user, UUID walletId, UpdateWalletBalanceRequest request) {
        Wallet wallet = findForEdit(user, walletId, request.version());
        wallet.setBalance(request.balance());
        return new UpdateWalletBalanceResponse(walletRepository.save(wallet).getId());
    }

    @Transactional
    public void changeBalance(UUID walletId, BigDecimal delta) {
        if (delta.signum() == 0) return;
        Wallet wallet = walletRepository.findById(walletId)
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.WALLET_NOT_FOUND));
        wallet.changeBalance(delta);
        walletRepository.save(wallet);
    }

    private Wallet findForEdit(AuthenticatedUser user, UUID walletId, Long version) {
        Wallet wallet = walletRepository.findAccessible(walletId, user.toUserQuery())
            .orElseThrow(() -> new AppRuntimeException(AppRuntimeExceptionMessages.WALLET_NOT_FOUND));
        if (!Objects.equals(wallet.getVersion(), version))
            throw new AppRuntimeException(AppRuntimeExceptionMessages.VERSION_CONFLICT);
        return wallet;
    }
}
