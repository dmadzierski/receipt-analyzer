package pl.madzierski.daniel.receipt;

import pl.madzierski.daniel.receipt.model.ProductPurchaseDto;
import pl.madzierski.daniel.receipt.model.ReceiptItemAmount;
import pl.madzierski.daniel.receipt.model.ReceiptItemDto;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ReceiptItemQueryRepository {
    List<ReceiptItemDto> findReceiptItemsByRevisionId(UUID revisionId);

    Map<UUID, List<ReceiptItemAmount>> findPreferredItemAmounts(Collection<UUID> receiptIds, UUID ownerId);

    List<ProductPurchaseDto> findPreferredPurchases(UUID ownerId, Collection<UUID> walletIds, LocalDateTime from, LocalDateTime to);
}
