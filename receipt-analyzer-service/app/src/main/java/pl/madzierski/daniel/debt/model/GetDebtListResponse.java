package pl.madzierski.daniel.debt.model;

import pl.madzierski.daniel.transaction.model.BankTransactionDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

public record GetDebtListResponse(
    BigDecimal totalAmount,
    BigDecimal totalReturned,
    BigDecimal totalRemaining,
    List<Person> persons
) {

    public GetDebtListResponse(Collection<PersonDto> persons, Collection<DebtDto> debts, Collection<RepaymentDto> repayments,
                               Map<UUID, BankTransactionDto> transactions) {
        this(persons.stream()
            .map(person -> new Person(person,
                debts.stream().filter(debt -> debt.personId().equals(person.id())).toList(),
                repayments.stream().filter(repayment -> repayment.personId().equals(person.id())).toList(),
                returnedByDebt(repayments), transactions))
            .sorted(Comparator.comparing(Person::remaining).reversed().thenComparing(Person::name, String.CASE_INSENSITIVE_ORDER))
            .toList());
    }

    private GetDebtListResponse(List<Person> persons) {
        this(sum(persons, Person::amount), sum(persons, Person::returned), sum(persons, Person::remaining), persons);
    }

    private static Map<UUID, BigDecimal> returnedByDebt(Collection<RepaymentDto> repayments) {
        Map<UUID, BigDecimal> returned = new HashMap<>();
        repayments.forEach(repayment -> repayment.allocations()
            .forEach(allocation -> returned.merge(allocation.debtId(), allocation.amount(), BigDecimal::add)));
        return returned;
    }

    private static <T> BigDecimal sum(Collection<T> values, Function<T, BigDecimal> amount) {
        return values.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record Person(UUID id, String name, BigDecimal amount, BigDecimal returned, BigDecimal remaining, List<Debt> debts,
                         List<Repayment> repayments) {

        Person(PersonDto person, List<DebtDto> debts, List<RepaymentDto> repayments, Map<UUID, BigDecimal> returnedByDebt,
               Map<UUID, BankTransactionDto> transactions) {
            this(person, debts.stream()
                    .map(debt -> new Debt(debt, returnedByDebt.getOrDefault(debt.id(), BigDecimal.ZERO), transactions.get(debt.transactionId())))
                    .sorted(Comparator.comparing(Debt::transactionDate, Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList(),
                repayments.stream()
                    .map(Repayment::new)
                    .sorted(Comparator.comparing(Repayment::date).reversed())
                    .toList());
        }

        private Person(PersonDto person, List<Debt> debts, List<Repayment> repayments) {
            this(person.id(), person.name(), sum(debts, Debt::amount), sum(debts, Debt::returned), sum(debts, Debt::remaining), debts,
                repayments);
        }
    }

    public record Debt(UUID id, long version, UUID walletId, UUID transactionId, LocalDate transactionDate, String counterparty,
                       String description, BigDecimal transactionAmount, BigDecimal amount, BigDecimal returned, BigDecimal remaining) {

        Debt(DebtDto debt, BigDecimal returned, BankTransactionDto transaction) {
            this(debt.id(), debt.version(), debt.walletId(), debt.transactionId(),
                transaction == null ? null : transaction.transactionDate(),
                transaction == null ? null : counterparty(transaction),
                transaction == null ? null : transaction.description(),
                transaction == null ? null : transaction.amount(),
                debt.amount(), returned, debt.amount().subtract(returned));
        }

        private static String counterparty(BankTransactionDto transaction) {
            return transaction.recipientName() != null && !transaction.recipientName().isBlank()
                ? transaction.recipientName() : transaction.senderName();
        }
    }

    public record Repayment(UUID id, UUID walletId, LocalDate date, BigDecimal amount, RepaymentKind kind, String description,
                            UUID categoryId, UUID transactionId, List<Allocation> allocations) {

        Repayment(RepaymentDto repayment) {
            this(repayment.id(), repayment.walletId(), repayment.date(), repayment.amount(), repayment.kind(), repayment.description(),
                repayment.categoryId(), repayment.transactionId(),
                repayment.allocations().stream().map(allocation -> new Allocation(allocation.debtId(), allocation.amount())).toList());
        }

        public record Allocation(UUID debtId, BigDecimal amount) {
        }
    }
}
