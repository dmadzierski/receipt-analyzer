package pl.madzierski.daniel.debt;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.madzierski.daniel.event.IntegrationEvent;
import pl.madzierski.daniel.readmodel.ReadModelSnapshotSource;

import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
class DebtSnapshotSource implements ReadModelSnapshotSource {

    private final SqlPersonRepository personRepository;
    private final SqlDebtRepository debtRepository;
    private final SqlRepaymentRepository repaymentRepository;

    @Override
    public int order() {
        return 70;
    }

    @Override
    public Stream<IntegrationEvent> snapshots() {
        return Stream.concat(
            personRepository.findAll().stream().map(SqlPerson::toPerson).map(DebtEventMapper::changed),
            Stream.concat(debtRepository.findAll().stream().map(SqlDebt::toDebt).map(DebtEventMapper::changed),
                repaymentRepository.findAll().stream().map(SqlRepayment::toRepayment).map(DebtEventMapper::changed)));
    }
}
