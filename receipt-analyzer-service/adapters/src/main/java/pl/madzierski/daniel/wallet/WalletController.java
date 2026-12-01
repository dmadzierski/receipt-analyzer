package pl.madzierski.daniel.wallet;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.madzierski.daniel.user.model.AuthenticatedUser;
import pl.madzierski.daniel.wallet.model.CreateWalletRequest;
import pl.madzierski.daniel.wallet.model.CreateWalletResponse;
import pl.madzierski.daniel.wallet.model.GetWalletDetailsResponse;
import pl.madzierski.daniel.wallet.model.GetWalletListResponse;
import pl.madzierski.daniel.wallet.model.UpdateWalletBalanceRequest;
import pl.madzierski.daniel.wallet.model.UpdateWalletBalanceResponse;
import pl.madzierski.daniel.wallet.model.UpdateWalletRequest;
import pl.madzierski.daniel.wallet.model.UpdateWalletResponse;

import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping(path = "/wallets", produces = MediaType.APPLICATION_JSON_VALUE)
class WalletController {

    private final WalletFacade walletFacade;

    @PostMapping
    ResponseEntity<CreateWalletResponse> addWallet(AuthenticatedUser user, @RequestBody @Valid CreateWalletRequest request) {
        return ResponseEntity.ok(this.walletFacade.addWallet(user, request));
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<GetWalletListResponse> getWallets(AuthenticatedUser user) {
        return ResponseEntity.ok(this.walletFacade.getWallets(user));
    }

    @GetMapping(path = "/{walletId}")
    ResponseEntity<GetWalletDetailsResponse> getWalletDetails(AuthenticatedUser user, @PathVariable UUID walletId) {
        return ResponseEntity.ok(this.walletFacade.getWalletDetails(user, walletId));
    }

    @PutMapping(path = "/{walletId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<UpdateWalletResponse> updateWallet(AuthenticatedUser user, @PathVariable UUID walletId,
                                                      @RequestBody @Valid UpdateWalletRequest request) {
        return ResponseEntity.ok(this.walletFacade.updateWallet(user, walletId, request));
    }

    @PutMapping(path = "/{walletId}/balance", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<UpdateWalletBalanceResponse> updateBalance(AuthenticatedUser user, @PathVariable UUID walletId,
                                                              @RequestBody @Valid UpdateWalletBalanceRequest request) {
        return ResponseEntity.ok(this.walletFacade.updateBalance(user, walletId, request));
    }
}
