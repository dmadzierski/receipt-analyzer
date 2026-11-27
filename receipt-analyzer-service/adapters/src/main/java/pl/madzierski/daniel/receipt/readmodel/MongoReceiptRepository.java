package pl.madzierski.daniel.receipt.readmodel;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import pl.madzierski.daniel.receipt.ReceiptQueryRepository;
import pl.madzierski.daniel.receipt.model.ReceiptDto;
import pl.madzierski.daniel.receipt.model.WalletReceiptDto;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

interface MongoReceiptRepository extends MongoRepository<MongoReceipt, UUID> {
    @Aggregation(pipeline = {
        "{ $match: { walletId: ?0 } }",
        "{ $lookup: { from: 'revisions', localField: 'preferredRevisionId', foreignField: '_id', as: 'preferred', pipeline: [ { $project: { paymentDate: 1, isCorrect: 1, totalPrice: 1 } } ] } }",
        "{ $unwind: { path: '$preferred', preserveNullAndEmptyArrays: true } }",
        "{ $project: { name: 1, createdDate: 1, storeId: 1, paymentDate: '$preferred.paymentDate', isCorrect: '$preferred.isCorrect', totalPrice: '$preferred.totalPrice', listDate: { $ifNull: ['$preferred.paymentDate', '$createdDate'] } } }",
        "{ $match: { listDate: { $gte: ?1, $lt: ?2 } } }",
        "{ $sort: { listDate: -1 } }"
    })
    List<WalletReceiptDto> findWalletReceipts(UUID walletId, LocalDateTime from, LocalDateTime to);

    @Aggregation(pipeline = {
        "{ $match: { walletId: ?0 } }",
        "{ $lookup: { from: 'revisions', localField: 'preferredRevisionId', foreignField: '_id', as: 'preferred', pipeline: [ { $project: { paymentDate: 1, isCorrect: 1, totalPrice: 1 } } ] } }",
        "{ $unwind: { path: '$preferred', preserveNullAndEmptyArrays: true } }",
        "{ $project: { name: 1, createdDate: 1, storeId: 1, paymentDate: '$preferred.paymentDate', isCorrect: '$preferred.isCorrect', totalPrice: '$preferred.totalPrice', listDate: { $ifNull: ['$preferred.paymentDate', '$createdDate'] } } }",
        "{ $sort: { listDate: -1 } }"
    })
    List<WalletReceiptDto> findAllWalletReceipts(UUID walletId);

    @Aggregation(pipeline = {
        "{ $match: { ownerId: ?0, walletId: { $in: ?1 }, preferredRevisionId: { $ne: null } } }",
        "{ $lookup: { from: 'revisions', localField: 'preferredRevisionId', foreignField: '_id', as: 'preferred' } }",
        "{ $unwind: '$preferred' }",
        "{ $set: { purchaseDate: { $ifNull: ['$preferred.paymentDate', '$createdDate'] } } }",
        "{ $match: { purchaseDate: { $gte: ?2, $lt: ?3 } } }",
        "{ $replaceRoot: { newRoot: '$preferred' } }"
    })
    List<MongoRevision> findPreferredRevisions(UUID ownerId, Collection<UUID> walletIds, LocalDateTime from, LocalDateTime to);

    Optional<MongoReceipt> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<MongoReceipt> findAllByIdInAndOwnerId(Collection<UUID> ids, UUID ownerId);
}

@Repository
@RequiredArgsConstructor
class ReceiptQueryRepositoryImpl implements ReceiptQueryRepository {

    private final MongoReceiptRepository receiptRepository;

    @Override
    public Collection<WalletReceiptDto> getWalletReceipts(UUID walletId, LocalDateTime from, LocalDateTime to) {
        return receiptRepository.findWalletReceipts(walletId, from, to);
    }

    @Override
    public Collection<WalletReceiptDto> getWalletReceipts(UUID walletId) {
        return receiptRepository.findAllWalletReceipts(walletId);
    }

    @Override
    public Optional<ReceiptDto> findById(UUID receiptId, UUID ownerId) {
        return receiptRepository.findByIdAndOwnerId(receiptId, ownerId).map(MongoReceipt::toDto);
    }

    @Override
    public Map<UUID, String> findNamesByIds(Collection<UUID> receiptIds, UUID ownerId) {
        Map<UUID, String> names = new HashMap<>();
        receiptRepository.findAllByIdInAndOwnerId(receiptIds, ownerId).forEach(receipt -> names.put(receipt.id(), receipt.name()));
        return names;
    }
}
