package pl.madzierski.daniel.debt.model;

import pl.madzierski.daniel.transaction.model.BankTransactionDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public record GetDebtListResponse(
    BigDecimal totalAmount,
    BigDecimal totalReturned,
    BigDecimal totalRemaining,
    List<Person> persons
) {

    public GetDebtListResponse(Collection<PersonDto> persons, Collection<DebtDto> debts, Map<UUID, BankTransactionDto> transactions) {
        this(persons.stream()
            .map(person -> new Person(person, debts.stream().filter(debt -> debt.personId().equals(person.id())).toList(), transactions))
            .sorted(Comparator.comparing(Person::remaining).reversed().thenComparing(Person::name, String.CASE_INSENSITIVE_ORDER))
            .toList());
    }

    private GetDebtListResponse(List<Person> persons) {
        this(sum(persons, Person::amount), sum(persons, Person::returned), sum(persons, Person::remaining), persons);
    }

    private static <T> BigDecimal sum(Collection<T> values, Function<T, BigDecimal> amount) {
        return values.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record Person(UUID id, String name, BigDecimal amount, BigDecimal returned, BigDecimal remaining, List<Debt> debts) {

        Person(PersonDto person, List<DebtDto> debts, Map<UUID, BankTransactionDto> transactions) {
            this(person, debts.stream()
                .map(debt -> new Debt(debt, transactions.get(debt.transactionId())))
                .sorted(Comparator.comparing(Debt::transactionDate, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList());
        }

        private Person(PersonDto person, List<Debt> debts) {
            this(person.id(), person.name(), sum(debts, Debt::amount), sum(debts, Debt::returnedAmount), sum(debts, Debt::remaining), debts);
        }
    }

    public record Debt(UUID id, long version, UUID transactionId, LocalDate transactionDate, String counterparty, String description,
                       BigDecimal transactionAmount, BigDecimal amount, BigDecimal returnedAmount, BigDecimal remaining) {

        Debt(DebtDto debt, BankTransactionDto transaction) {
            this(debt.id(), debt.version(), debt.transactionId(),
                transaction == null ? null : transaction.transactionDate(),
                transaction == null ? null : counterparty(transaction),
                transaction == null ? null : transaction.description(),
                transaction == null ? null : transaction.amount(),
                debt.amount(), debt.returnedAmount(), debt.amount().subtract(debt.returnedAmount()));
        }

        private static String counterparty(BankTransactionDto transaction) {
            return transaction.recipientName() != null && !transaction.recipientName().isBlank()
                ? transaction.recipientName() : transaction.senderName();
        }
    }
}
