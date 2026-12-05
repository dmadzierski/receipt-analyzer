package pl.madzierski.daniel.debt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.debt.model.CreateDebtsRequest;
import pl.madzierski.daniel.debt.model.CreatePersonRequest;
import pl.madzierski.daniel.debt.model.CreateRepaymentRequest;
import pl.madzierski.daniel.debt.model.GetDebtListResponse;
import pl.madzierski.daniel.debt.model.GetIncomingTransactionsResponse;
import pl.madzierski.daniel.debt.model.RepaymentKind;
import pl.madzierski.daniel.debt.model.UpdateDebtRequest;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class DebtFacadeIT extends IntegrationTest {

    @Autowired
    private DebtFacade debtFacade;

    private AuthenticatedUser user;
    private UUID walletId;
    private UUID dinner;

    @BeforeEach
    void createWalletAndExpense() {
        UUID userId = createUser("debt-user");
        user = new AuthenticatedUser(userId);
        walletId = createWallet(userId, "Konto");
        dinner = insertTransaction(walletId, "-120.00", "Kolacja", LocalDate.now().minusDays(5));
    }

    @Test
    void cashRepaymentLowersWhatPersonOwesAndRaisesWalletBalance() {
        UUID kasia = person("Kasia");
        UUID tomek = person("Tomek");
        List<UUID> debts = debtFacade.createDebts(user, new CreateDebtsRequest(dinner, List.of(
            new CreateDebtsRequest.NewDebt(kasia, new BigDecimal("40.00")),
            new CreateDebtsRequest.NewDebt(tomek, new BigDecimal("40.00"))))).ids();

        debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.CASH, "15.00", null, null, allocation(debts.getFirst(), "15.00")));
        flush();

        GetDebtListResponse response = debts();
        assertThat(response.totalAmount()).isEqualByComparingTo("80.00");
        assertThat(response.totalReturned()).isEqualByComparingTo("15.00");
        assertThat(response.totalRemaining()).isEqualByComparingTo("65.00");
        assertThat(response.persons())
            .extracting(GetDebtListResponse.Person::name, person -> plain(person.remaining()), person -> person.repayments().size())
            .containsExactly(tuple("Tomek", "40", 0), tuple("Kasia", "25", 1));
        assertThat(balance(walletId)).isEqualByComparingTo("15.00");
    }

    @Test
    void repaymentIsSplitAcrossDebtsAndCannotExceedThem() {
        UUID lunch = insertTransaction(walletId, "-50.00", "Obiad", LocalDate.now().minusDays(2));
        UUID kasia = person("Kasia");
        UUID dinnerDebt = debt(dinner, kasia, "40.00");
        UUID lunchDebt = debt(lunch, kasia, "30.00");

        debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.CASH, "50.00", null, null,
            allocation(dinnerDebt, "40.00"), allocation(lunchDebt, "10.00")));
        flush();

        assertThat(debts().persons().getFirst().debts())
            .extracting(GetDebtListResponse.Debt::description, debt -> plain(debt.remaining()))
            .containsExactly(tuple("Kolacja", "0"), tuple("Obiad", "20"));
        assertError(() -> debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.CASH, "25.00", null, null,
            allocation(lunchDebt, "25.00"))), AppRuntimeExceptionMessages.REPAYMENT_EXCEEDS_DEBT);
        assertError(() -> debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.CASH, "15.00", null, null,
            allocation(lunchDebt, "10.00"))), AppRuntimeExceptionMessages.REPAYMENT_ALLOCATION_MISMATCH);
    }

    @Test
    void transferRepaymentUsesIncomingTransactionOnceWithoutChangingBalance() {
        UUID kasia = person("Kasia");
        UUID debt = debt(dinner, kasia, "40.00");
        UUID blik = insertTransaction(walletId, "40.00", "BLIK od Kasi", LocalDate.now().minusYears(2));
        flush();
        assertThat(incoming()).extracting(GetIncomingTransactionsResponse.Transaction::id).containsExactly(blik);

        debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.TRANSFER, "40.00", null, blik, allocation(debt, "40.00")));
        flush();

        assertThat(balance(walletId)).isEqualByComparingTo("0");
        assertThat(incoming()).isEmpty();
        assertThat(debts().totalRemaining()).isEqualByComparingTo("0");
        assertError(() -> debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.TRANSFER, "1.00", null, blik,
            allocation(debt, "1.00"))), AppRuntimeExceptionMessages.REPAYMENT_TRANSACTION_INVALID);
    }

    @Test
    void deletingRepaymentRevertsBalanceAndRepaidDebtCannotBeDeletedOrShrunkBelowIt() {
        UUID kasia = person("Kasia");
        UUID debt = debt(dinner, kasia, "40.00");
        UUID repaymentId = debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.CASH, "30.00", null, null,
            allocation(debt, "30.00"))).id();
        flush();

        assertError(() -> debtFacade.deleteDebt(user, debt), AppRuntimeExceptionMessages.DEBT_HAS_REPAYMENTS);
        assertError(() -> debtFacade.updateDebt(user, debt, new UpdateDebtRequest(new BigDecimal("20.00"), version("debt", debt))),
            AppRuntimeExceptionMessages.DEBT_BELOW_RETURNED);

        debtFacade.deleteRepayment(user, repaymentId);
        flush();

        assertThat(balance(walletId)).isEqualByComparingTo("0");
        assertThat(debts().totalReturned()).isEqualByComparingTo("0");
    }

    @Test
    void debtsAndRepaymentsAreListedPerWallet() {
        UUID savings = createWallet(user.id(), "Oszczędności");
        UUID trip = insertTransaction(savings, "-300.00", "Wyjazd", LocalDate.now().minusDays(3));
        UUID kasia = person("Kasia");
        debt(dinner, kasia, "40.00");
        UUID tripDebt = debt(trip, kasia, "100.00");

        assertError(() -> debtFacade.createRepayment(user, repayment(kasia, RepaymentKind.CASH, "10.00", null, null,
            allocation(tripDebt, "10.00"))), AppRuntimeExceptionMessages.DEBT_NOT_FOUND);
        flush();

        assertThat(debtFacade.getDebts(user, List.of(walletId)).totalAmount()).isEqualByComparingTo("40.00");
        assertThat(debtFacade.getDebts(user, List.of(savings)).totalAmount()).isEqualByComparingTo("100.00");
        assertThat(debtFacade.getDebts(user, List.of(walletId, savings)).totalAmount()).isEqualByComparingTo("140.00");
    }

    @Test
    void debtsCannotExceedTheExpense() {
        UUID kasia = person("Kasia");
        debt(dinner, kasia, "100.00");

        assertError(() -> debtFacade.createDebts(user, new CreateDebtsRequest(dinner,
            List.of(new CreateDebtsRequest.NewDebt(kasia, new BigDecimal("20.01"))))), AppRuntimeExceptionMessages.DEBT_EXCEEDS_TRANSACTION);
    }

    @Test
    void onlyOwnExpensesAndPeopleCanBeUsed() {
        UUID kasia = person("Kasia");
        UUID salary = insertTransaction(walletId, "5000.00", "Pensja", LocalDate.now());
        AuthenticatedUser stranger = new AuthenticatedUser(createUser("debt-stranger"));
        UUID strangersPerson = debtFacade.createPerson(stranger, new CreatePersonRequest("Ola")).id();

        assertError(() -> debtFacade.createDebts(user, new CreateDebtsRequest(salary,
            List.of(new CreateDebtsRequest.NewDebt(kasia, BigDecimal.TEN)))), AppRuntimeExceptionMessages.TRANSACTION_NOT_FOUND);
        assertError(() -> debtFacade.createDebts(stranger, new CreateDebtsRequest(dinner,
            List.of(new CreateDebtsRequest.NewDebt(strangersPerson, BigDecimal.TEN)))), AppRuntimeExceptionMessages.TRANSACTION_NOT_FOUND);
        assertError(() -> debtFacade.createDebts(user, new CreateDebtsRequest(dinner,
            List.of(new CreateDebtsRequest.NewDebt(strangersPerson, BigDecimal.TEN)))), AppRuntimeExceptionMessages.PERSON_NOT_FOUND);
    }

    @Test
    void personNamesAreUniqueIgnoringCaseAndPersonWithDebtsCannotBeDeleted() {
        UUID kasia = person("Kasia");
        debt(dinner, kasia, "10.00");

        assertError(() -> debtFacade.createPerson(user, new CreatePersonRequest(" kasia ")), AppRuntimeExceptionMessages.PERSON_ALREADY_EXISTS);
        assertError(() -> debtFacade.deletePerson(user, kasia), AppRuntimeExceptionMessages.PERSON_IN_USE);
    }

    private UUID person(String name) {
        return debtFacade.createPerson(user, new CreatePersonRequest(name)).id();
    }

    private UUID debt(UUID transactionId, UUID personId, String amount) {
        return debtFacade.createDebts(user, new CreateDebtsRequest(transactionId,
            List.of(new CreateDebtsRequest.NewDebt(personId, new BigDecimal(amount))))).ids().getFirst();
    }

    private CreateRepaymentRequest repayment(UUID personId, RepaymentKind kind, String amount, UUID categoryId, UUID transactionId,
                                             CreateRepaymentRequest.Allocation... allocations) {
        return new CreateRepaymentRequest(walletId, personId, LocalDate.now(), new BigDecimal(amount), kind, null, categoryId, transactionId,
            List.of(allocations));
    }

    private static CreateRepaymentRequest.Allocation allocation(UUID debtId, String amount) {
        return new CreateRepaymentRequest.Allocation(debtId, new BigDecimal(amount));
    }

    private GetDebtListResponse debts() {
        return debtFacade.getDebts(user, List.of(walletId));
    }

    private List<GetIncomingTransactionsResponse.Transaction> incoming() {
        return debtFacade.getIncomingTransactions(user, walletId).transactions();
    }

    private BigDecimal balance(UUID walletId) {
        return jdbcTemplate.queryForObject("SELECT balance FROM wallet WHERE id = ?", BigDecimal.class, walletId);
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private UUID insertTransaction(UUID walletId, String amount, String description, LocalDate date) {
        return jdbcTemplate.queryForObject("INSERT INTO bank_transaction (id, created_date, wallet_id, owner_id, transaction_date, amount, "
                + "description, import_key) SELECT gen_random_uuid(), now(), w.id, w.user_id, ?, CAST(? AS numeric), ?, "
                + "md5(random()::text) FROM wallet w WHERE w.id = ? RETURNING id",
            UUID.class, date, amount, description, walletId);
    }
}
