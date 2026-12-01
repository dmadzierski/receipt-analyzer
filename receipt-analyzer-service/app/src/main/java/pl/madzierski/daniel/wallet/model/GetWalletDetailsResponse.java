package pl.madzierski.daniel.wallet.model;

import java.math.BigDecimal;
import java.util.UUID;

public record GetWalletDetailsResponse(
    UUID id,
    long version,
    String name,
    BigDecimal balance
) {

    public GetWalletDetailsResponse(WalletDto wallet) {
        this(wallet.getId(), wallet.getVersion(), wallet.getName(), wallet.getBalance());
    }
}
