package pl.madzierski.daniel.debt;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import pl.madzierski.daniel.debt.model.CreateRepaymentRequest;
import pl.madzierski.daniel.debt.model.IncomingTransaction;
import pl.madzierski.daniel.debt.model.RepaymentAllocation;
import pl.madzierski.daniel.transaction.model.TransactionSummaryDto;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class DebtMapper {

    static List<RepaymentAllocation> toAllocations(CreateRepaymentRequest request) {
        return request.allocations().stream().map(allocation -> new RepaymentAllocation(allocation.debtId(), allocation.amount())).toList();
    }

    static IncomingTransaction toIncomingTransaction(TransactionSummaryDto transaction) {
        return new IncomingTransaction(transaction.id(), transaction.walletId(), transaction.amount(), transaction.transfer());
    }
}
