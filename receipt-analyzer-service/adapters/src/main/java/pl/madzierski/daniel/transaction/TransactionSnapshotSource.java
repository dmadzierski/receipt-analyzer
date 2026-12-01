package pl.madzierski.daniel.transaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.madzierski.daniel.event.IntegrationEvent;
import pl.madzierski.daniel.readmodel.ReadModelSnapshotSource;

import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
class TransactionSnapshotSource implements ReadModelSnapshotSource {

    private final SqlBankTransactionRepository repository;

    @Override
    public int order() {
        return 60;
    }

    @Override
    public Stream<IntegrationEvent> snapshots() {
        return repository.findAll().stream().map(SqlBankTransaction::toBankTransaction).map(TransactionEventMapper::changed);
    }
}
