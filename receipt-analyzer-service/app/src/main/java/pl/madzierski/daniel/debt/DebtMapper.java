package pl.madzierski.daniel.debt;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import pl.madzierski.daniel.debt.model.CreateRepaymentRequest;
import pl.madzierski.daniel.debt.model.RepaymentAllocation;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class DebtMapper {

    static List<RepaymentAllocation> toAllocations(CreateRepaymentRequest request) {
        return request.allocations().stream().map(allocation -> new RepaymentAllocation(allocation.debtId(), allocation.amount())).toList();
    }
}
