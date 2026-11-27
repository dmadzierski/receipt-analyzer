package pl.madzierski.daniel.receipt.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.product_dict.ProductDictQueryRepository;
import pl.madzierski.daniel.receipt.ReceiptItemQueryRepository;
import pl.madzierski.daniel.receipt.ReceiptRevisionQueryRepository;
import pl.madzierski.daniel.receipt.model.ProductPurchaseDto;
import pl.madzierski.daniel.receipt.model.ReceiptItemAmount;
import pl.madzierski.daniel.receipt.model.ReceiptItemDto;
import pl.madzierski.daniel.receipt.model.ReceiptRevisionDto;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

interface MongoRevisionRepository extends MongoRepository<MongoRevision, UUID> {
    List<MongoRevision> findAllByReceiptId(UUID receiptId);

    void deleteAllByReceiptId(UUID receiptId);
}

@Repository
@RequiredArgsConstructor
class ReceiptRevisionQueryRepositoryImpl implements ReceiptRevisionQueryRepository {

    private final MongoReceiptRepository receiptRepository;
    private final MongoRevisionRepository revisionRepository;

    @Override
    public List<ReceiptRevisionDto> getRevisionsByReceiptId(UUID receiptId, UUID ownerId) {
        return receiptRepository.findByIdAndOwnerId(receiptId, ownerId)
            .map(receipt -> revisionRepository.findAllByReceiptId(receiptId).stream().map(revision -> revision.toDto(receipt)).toList())
            .orElse(List.of());
    }

    @Override
    public Optional<ReceiptRevisionDto> getRevisionById(UUID revisionId, UUID ownerId) {
        return revisionRepository.findById(revisionId)
            .flatMap(revision -> receiptRepository.findByIdAndOwnerId(revision.receiptId(), ownerId).map(revision::toDto));
    }
}

@Repository
@RequiredArgsConstructor
class ReceiptItemQueryRepositoryImpl implements ReceiptItemQueryRepository {

    private final MongoRevisionRepository revisionRepository;
    private final MongoReceiptRepository receiptRepository;
    private final ProductDictQueryRepository productDictQueryRepository;

    @Override
    public List<ReceiptItemDto> findReceiptItemsByRevisionId(UUID revisionId) {
        return revisionRepository.findById(revisionId)
            .map(revision -> revision.toItemDtos(productNames(revision)))
            .orElse(List.of());
    }

    @Override
    public Map<UUID, List<ReceiptItemAmount>> findPreferredItemAmounts(Collection<UUID> receiptIds, UUID ownerId) {
        if (receiptIds.isEmpty()) return Map.of();
        Map<UUID, UUID> receiptByRevision = receiptRepository.findAllByIdInAndOwnerId(receiptIds, ownerId).stream()
            .filter(receipt -> receipt.preferredRevisionId() != null)
            .collect(Collectors.toMap(MongoReceipt::preferredRevisionId, MongoReceipt::id));
        List<MongoRevision> revisions = revisionRepository.findAllById(receiptByRevision.keySet());
        Map<UUID, String> productNames = productNames(revisions);
        return revisions.stream()
            .collect(Collectors.toMap(revision -> receiptByRevision.get(revision.id()), revision -> revision.itemAmounts(productNames)));
    }

    @Override
    public List<ProductPurchaseDto> findPreferredPurchases(UUID ownerId, Collection<UUID> walletIds, LocalDateTime from, LocalDateTime to) {
        if (walletIds.isEmpty()) return List.of();
        List<MongoRevision> revisions = receiptRepository.findPreferredRevisions(ownerId, walletIds, from, to);
        Map<UUID, String> productNames = productNames(revisions);
        return revisions.stream().flatMap(revision -> revision.toPurchases(productNames).stream()).toList();
    }

    private Map<UUID, String> productNames(List<MongoRevision> revisions) {
        return productDictQueryRepository.findNamesByIds(revisions.stream()
            .flatMap(revision -> revision.items().stream())
            .map(MongoRevision.Item::productId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet()));
    }

    private Map<UUID, String> productNames(MongoRevision revision) {
        return productDictQueryRepository.findNamesByIds(revision.productIds());
    }
}
