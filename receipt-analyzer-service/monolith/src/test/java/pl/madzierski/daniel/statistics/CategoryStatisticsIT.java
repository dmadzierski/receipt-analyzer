package pl.madzierski.daniel.statistics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.statistics.model.GetCategoryStatisticsResponse;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class CategoryStatisticsIT extends IntegrationTest {

    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    @Autowired
    private StatisticsFacade statisticsFacade;

    private AuthenticatedUser user;
    private UUID homeWallet;
    private UUID cardWallet;
    private UUID strangerWallet;
    private UUID fuel;
    private UUID dairy;

    @BeforeEach
    void createTransactions() {
        UUID userId = createUser("category-statistics-user");
        user = new AuthenticatedUser(userId);
        homeWallet = createWallet(userId, "Dom");
        cardWallet = createWallet(userId, "Karta");
        strangerWallet = createWallet(createUser("category-statistics-stranger"), "Obcy");
        fuel = insertCategory("Paliwo");
        dairy = insertCategory("Nabiał");
        UUID milk = insertProduct("Mleko");
        UUID bread = insertProduct("Chleb");
        jdbcTemplate.update("UPDATE product SET category_id = ? WHERE id = ?", dairy, milk);

        insertTransaction(homeWallet, LocalDate.of(2026, 11, 5), "-100.00", fuel, null);
        insertTransaction(homeWallet, LocalDate.of(2026, 11, 10), "-20.00", null, null);
        insertTransaction(homeWallet, LocalDate.of(2026, 11, 30), "-1.00", fuel, null);
        insertTransaction(homeWallet, LocalDate.of(2026, 11, 15), "500.00", fuel, null);
        insertTransaction(homeWallet, LocalDate.of(2026, 10, 31), "-50.00", fuel, null);
        insertTransaction(strangerWallet, LocalDate.of(2026, 11, 5), "-999.00", fuel, null);

        UUID receipt = insertReceipt(cardWallet, null, "Biedronka");
        UUID preferred = insertRevision(receipt, "BIEDRONKA_JSON", "17.00", true, true, LocalDateTime.of(2026, 11, 12, 9, 0));
        insertItem(preferred, "MLEKO", milk, "12.00");
        insertItem(preferred, "CHLEB", bread, "5.00");
        UUID other = insertRevision(receipt, "BIEDRONKA_JSON", "80.00", true, LocalDateTime.of(2026, 11, 12, 9, 0));
        insertItem(other, "MLEKO", milk, "80.00");
        insertTransaction(cardWallet, LocalDate.of(2026, 11, 12), "-30.00", fuel, receipt);
        flush();
    }

    @Test
    void sumsExpensesByOwnCategoryOrByProductCategoriesOfAttachedReceipt() {
        GetCategoryStatisticsResponse statistics = statisticsFacade.getCategoryStatistics(user,
            List.of(homeWallet, cardWallet, strangerWallet), FROM, TO, false);

        assertThat(statistics.totalSpent()).isEqualByComparingTo("138.00");
        assertThat(statistics.categories())
            .extracting(GetCategoryStatisticsResponse.Category::categoryId,
                category -> category.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple(fuel, "101"), tuple(null, "25"), tuple(dairy, "12"));
    }

    @Test
    void transfersBetweenWalletsAreHiddenUnlessIncluded() {
        UUID outgoing = transactionId(homeWallet, "-100.00");
        UUID incoming = jdbcTemplate.queryForObject("INSERT INTO bank_transaction (id, created_date, wallet_id, owner_id, transaction_date, "
                + "amount, import_key) SELECT gen_random_uuid(), now(), w.id, w.user_id, DATE '2026-11-05', 100.00, 'incoming' FROM wallet w "
                + "WHERE w.id = ? RETURNING id",
            UUID.class, cardWallet);
        jdbcTemplate.update("UPDATE bank_transaction SET transfer_transaction_id = ?, transfer_wallet_id = ? WHERE id = ?", incoming, cardWallet, outgoing);
        jdbcTemplate.update("UPDATE bank_transaction SET transfer_transaction_id = ?, transfer_wallet_id = ? WHERE id = ?", outgoing, homeWallet, incoming);
        flush();

        assertThat(statisticsFacade.getCategoryStatistics(user, List.of(homeWallet, cardWallet), FROM, TO, false).categories())
            .extracting(GetCategoryStatisticsResponse.Category::categoryId, category -> category.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple(null, "25"), tuple(dairy, "12"), tuple(fuel, "1"));
        assertThat(statisticsFacade.getCategoryStatistics(user, List.of(homeWallet, cardWallet), FROM, TO, true).totalSpent())
            .isEqualByComparingTo("138.00");
    }

    @Test
    void purchaseRepaymentCountsAsOwnSpendingInItsCategory() {
        UUID person = jdbcTemplate.queryForObject(
            "INSERT INTO person (id, created_date, owner_id, name) VALUES (gen_random_uuid(), now(), ?, 'Kasia') RETURNING id",
            UUID.class, user.id());
        insertDebt(person, transactionId(homeWallet, "-100.00"), "7.00");
        UUID debt = jdbcTemplate.queryForObject("SELECT id FROM debt WHERE person_id = ?", UUID.class, person);
        UUID repayment = jdbcTemplate.queryForObject("INSERT INTO repayment (id, created_date, owner_id, wallet_id, person_id, repayment_date, "
                + "amount, kind, description, category_id) VALUES (gen_random_uuid(), now(), ?, ?, ?, DATE '2026-11-15', 7.00, 'PURCHASE', "
                + "'Kawa', ?) RETURNING id",
            UUID.class, user.id(), homeWallet, person, dairy);
        jdbcTemplate.update("INSERT INTO repayment_allocation (repayment_id, debt_id, amount) VALUES (?, ?, 7.00)", repayment, debt);
        flush();

        GetCategoryStatisticsResponse statistics = statisticsFacade.getCategoryStatistics(user, List.of(homeWallet, cardWallet), FROM, TO, false);

        assertThat(statistics.totalSpent()).isEqualByComparingTo("138.00");
        assertThat(statistics.categories())
            .extracting(GetCategoryStatisticsResponse.Category::categoryId, category -> category.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple(fuel, "94"), tuple(null, "25"), tuple(dairy, "19"));
        assertThat(statistics.categories().getLast().transactions())
            .extracting(GetCategoryStatisticsResponse.Transaction::counterparty, GetCategoryStatisticsResponse.Transaction::description)
            .containsExactly(tuple("Kasia", "Kawa"));
    }

    @Test
    void debtsOfOtherPeopleAreSubtractedFromTheirTransactionsInProportion() {
        UUID person = jdbcTemplate.queryForObject(
            "INSERT INTO person (id, created_date, owner_id, name) VALUES (gen_random_uuid(), now(), ?, 'Kasia') RETURNING id",
            UUID.class, user.id());
        insertDebt(person, transactionId(homeWallet, "-100.00"), "60.00");
        insertDebt(person, transactionId(cardWallet, "-30.00"), "8.50");
        flush();

        GetCategoryStatisticsResponse statistics = statisticsFacade.getCategoryStatistics(user, List.of(homeWallet, cardWallet), FROM, TO, false);

        assertThat(statistics.totalSpent()).isEqualByComparingTo("69.50");
        assertThat(statistics.categories())
            .extracting(GetCategoryStatisticsResponse.Category::categoryId,
                category -> category.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple(fuel, "41"), tuple(null, "22.5"), tuple(dairy, "6"));
    }

    @Test
    void eachCategoryListsItsReceiptProductsAndTransactionsWithoutReceipt() {
        List<GetCategoryStatisticsResponse.Category> categories = statisticsFacade.getCategoryStatistics(user,
            List.of(homeWallet, cardWallet), FROM, TO, false).categories();

        GetCategoryStatisticsResponse.Category fuelCategory = categories.getFirst();
        assertThat(fuelCategory.products()).isEmpty();
        assertThat(fuelCategory.transactions())
            .extracting(GetCategoryStatisticsResponse.Transaction::transactionDate,
                transaction -> transaction.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple(LocalDate.of(2026, 11, 30), "1"), tuple(LocalDate.of(2026, 11, 5), "100"));

        GetCategoryStatisticsResponse.Category uncategorized = categories.get(1);
        assertThat(uncategorized.products())
            .extracting(GetCategoryStatisticsResponse.Product::name, product -> product.amount().stripTrailingZeros().toPlainString(),
                GetCategoryStatisticsResponse.Product::itemCount)
            .containsExactly(tuple("Chleb", "5", 1L));
        assertThat(uncategorized.transactions())
            .extracting(transaction -> transaction.amount().stripTrailingZeros().toPlainString())
            .containsExactly("20");

        GetCategoryStatisticsResponse.Category dairyCategory = categories.get(2);
        assertThat(dairyCategory.products())
            .extracting(GetCategoryStatisticsResponse.Product::name, product -> product.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple("Mleko", "12"));
        assertThat(dairyCategory.transactions()).isEmpty();
    }

    @Test
    void transactionWithReceiptWithoutPricedItemsCountsInItsOwnCategory() {
        UUID emptyWallet = createWallet(user.id(), "Pusty");
        UUID receipt = insertReceipt(emptyWallet, null, "Bez rewizji");
        insertTransaction(emptyWallet, LocalDate.of(2026, 11, 20), "-40.00", fuel, receipt);
        flush();

        GetCategoryStatisticsResponse statistics = statisticsFacade.getCategoryStatistics(user, List.of(emptyWallet), FROM, TO, false);

        assertThat(statistics.categories())
            .extracting(GetCategoryStatisticsResponse.Category::categoryId,
                category -> category.amount().stripTrailingZeros().toPlainString(), category -> category.transactions().size())
            .containsExactly(tuple(fuel, "40", 1));
    }

    @Test
    void countsOnlySelectedWallets() {
        GetCategoryStatisticsResponse statistics = statisticsFacade.getCategoryStatistics(user, List.of(cardWallet), FROM, TO, false);

        assertThat(statistics.categories())
            .extracting(GetCategoryStatisticsResponse.Category::categoryId,
                category -> category.amount().stripTrailingZeros().toPlainString())
            .containsExactly(tuple(dairy, "12"), tuple(null, "5"));
        assertThat(statisticsFacade.getCategoryStatistics(user, List.of(), FROM, TO, false).categories()).isEmpty();
    }

    @Test
    void rejectsPeriodEndingBeforeItStarts() {
        assertError(() -> statisticsFacade.getCategoryStatistics(user, List.of(homeWallet), TO, FROM, false),
            AppRuntimeExceptionMessages.INVALID_REQUEST);
    }

    private UUID transactionId(UUID walletId, String amount) {
        return jdbcTemplate.queryForObject("SELECT id FROM bank_transaction WHERE wallet_id = ? AND amount = CAST(? AS numeric)",
            UUID.class, walletId, amount);
    }

    private void insertDebt(UUID personId, UUID transactionId, String amount) {
        jdbcTemplate.update("INSERT INTO debt (id, created_date, owner_id, person_id, transaction_id, wallet_id, amount) "
                + "SELECT gen_random_uuid(), now(), ?, ?, t.id, t.wallet_id, CAST(? AS numeric) FROM bank_transaction t WHERE t.id = ?",
            user.id(), personId, amount, transactionId);
    }

    private UUID insertCategory(String name) {
        return jdbcTemplate.queryForObject(
            "INSERT INTO product_category (id, created_date, name) VALUES (gen_random_uuid(), now(), ?) RETURNING id", UUID.class, name);
    }

    private void insertItem(UUID revisionId, String name, UUID productId, String totalPrice) {
        jdbcTemplate.update("UPDATE receipt_item SET total_price = CAST(? AS numeric) WHERE id = ?", totalPrice,
            insertItem(revisionId, name, productId));
    }

    private void insertTransaction(UUID walletId, LocalDate date, String amount, UUID categoryId, UUID receiptId) {
        jdbcTemplate.update("INSERT INTO bank_transaction (id, created_date, wallet_id, owner_id, transaction_date, amount, "
                + "import_key, category_id, receipt_id) SELECT gen_random_uuid(), now(), w.id, w.user_id, ?, CAST(? AS numeric), "
                + "md5(random()::text), ?, ? FROM wallet w WHERE w.id = ?",
            date, amount, categoryId, receiptId, walletId);
    }
}
