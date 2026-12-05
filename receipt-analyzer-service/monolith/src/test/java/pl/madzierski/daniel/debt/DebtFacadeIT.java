package pl.madzierski.daniel.debt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.debt.model.CreateDebtsRequest;
import pl.madzierski.daniel.debt.model.CreatePersonRequest;
import pl.madzierski.daniel.debt.model.GetDebtListResponse;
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
        dinner = insertTransaction(walletId, "-120.00", "Kolacja");
    }

    @Test
    void splitsExpenseBetweenPeopleAndSumsWhatTheyOwe() {
        UUID kasia = person("Kasia");
        UUID tomek = person("Tomek");

        debtFacade.createDebts(user, new CreateDebtsRequest(dinner, List.of(
            new CreateDebtsRequest.NewDebt(kasia, new BigDecimal("40.00")),
            new CreateDebtsRequest.NewDebt(tomek, new BigDecimal("40.00")))));
        flush();
        GetDebtListResponse.Debt kasiaDebt = debts().persons().stream().filter(p -> p.id().equals(kasia)).findFirst().orElseThrow()
            .debts().getFirst();
        debtFacade.updateDebt(user, kasiaDebt.id(), new UpdateDebtRequest(new BigDecimal("40.00"), new BigDecimal("15.00"),
            kasiaDebt.version()));
        flush();

        GetDebtListResponse debts = debts();
        assertThat(debts.totalAmount()).isEqualByComparingTo("80.00");
        assertThat(debts.totalReturned()).isEqualByComparingTo("15.00");
        assertThat(debts.totalRemaining()).isEqualByComparingTo("65.00");
        assertThat(debts.persons())
            .extracting(GetDebtListResponse.Person::name, person -> person.remaining().stripTrailingZeros().toPlainString())
            .containsExactly(tuple("Tomek", "40"), tuple("Kasia", "25"));
        assertThat(debts.persons().getFirst().debts())
            .extracting(GetDebtListResponse.Debt::description, GetDebtListResponse.Debt::transactionDate)
            .containsExactly(tuple("Kolacja", LocalDate.of(2026, 11, 20)));
    }

    @Test
    void debtsCannotExceedTheExpense() {
        UUID kasia = person("Kasia");
        debtFacade.createDebts(user, new CreateDebtsRequest(dinner, List.of(new CreateDebtsRequest.NewDebt(kasia, new BigDecimal("100.00")))));

        assertError(() -> debtFacade.createDebts(user, new CreateDebtsRequest(dinner,
            List.of(new CreateDebtsRequest.NewDebt(kasia, new BigDecimal("20.01"))))), AppRuntimeExceptionMessages.DEBT_EXCEEDS_TRANSACTION);
    }

    @Test
    void onlyOwnExpensesAndPeopleCanBeUsed() {
        UUID kasia = person("Kasia");
        UUID salary = insertTransaction(walletId, "5000.00", "Pensja");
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
    void returnedAmountAboveDebtAndStaleVersionAreRejected() {
        UUID kasia = person("Kasia");
        UUID debtId = debtFacade.createDebts(user, new CreateDebtsRequest(dinner,
            List.of(new CreateDebtsRequest.NewDebt(kasia, new BigDecimal("40.00"))))).ids().getFirst();
        long version = version("debt", debtId);

        assertError(() -> debtFacade.updateDebt(user, debtId, new UpdateDebtRequest(new BigDecimal("40.00"), new BigDecimal("41.00"), version)),
            AppRuntimeExceptionMessages.DEBT_RETURNED_TOO_HIGH);
        assertError(() -> debtFacade.updateDebt(user, debtId, new UpdateDebtRequest(new BigDecimal("40.00"), BigDecimal.ONE, version + 1)),
            AppRuntimeExceptionMessages.VERSION_CONFLICT);
    }

    @Test
    void personNamesAreUniqueIgnoringCaseAndPersonWithDebtsCannotBeDeleted() {
        UUID kasia = person("Kasia");
        debtFacade.createDebts(user, new CreateDebtsRequest(dinner, List.of(new CreateDebtsRequest.NewDebt(kasia, BigDecimal.TEN))));

        assertError(() -> debtFacade.createPerson(user, new CreatePersonRequest(" kasia ")), AppRuntimeExceptionMessages.PERSON_ALREADY_EXISTS);
        assertError(() -> debtFacade.deletePerson(user, kasia), AppRuntimeExceptionMessages.PERSON_IN_USE);
    }

    private UUID person(String name) {
        return debtFacade.createPerson(user, new CreatePersonRequest(name)).id();
    }

    private GetDebtListResponse debts() {
        return debtFacade.getDebts(user);
    }

    private UUID insertTransaction(UUID walletId, String amount, String description) {
        return jdbcTemplate.queryForObject("INSERT INTO bank_transaction (id, created_date, wallet_id, owner_id, transaction_date, amount, "
                + "description, import_key) SELECT gen_random_uuid(), now(), w.id, w.user_id, DATE '2026-11-20', CAST(? AS numeric), ?, "
                + "md5(random()::text) FROM wallet w WHERE w.id = ? RETURNING id",
            UUID.class, amount, description, walletId);
    }
}
