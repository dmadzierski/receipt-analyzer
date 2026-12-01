package pl.madzierski.daniel.receipt;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface ReceiptLinks {
    void receiptDeleted(UUID receiptId);

    Set<UUID> attachedReceiptIds(Collection<UUID> receiptIds);
}
