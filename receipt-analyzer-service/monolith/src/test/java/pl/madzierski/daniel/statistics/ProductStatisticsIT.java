package pl.madzierski.daniel.statistics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.madzierski.daniel.IntegrationTest;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.statistics.model.GetProductStatisticsResponse;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class ProductStatisticsIT extends IntegrationTest {

    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    @Autowired
    private StatisticsFacade statisticsFacade;

    private AuthenticatedUser user;
    private UUID homeWallet;
    private UUID workWallet;
    private UUID strangerWallet;
    private UUID milk;

    @BeforeEach
    void createReceipts() {
        UUID userId = createUser("statistics-user");
        user = new AuthenticatedUser(userId);
        homeWallet = createWallet(userId, "Dom");
        workWallet = createWallet(userId, "Praca");
        strangerWallet = createWallet(createUser("statistics-stranger"), "Obcy");
        milk = insertProduct("Mleko");

        UUID homeReceipt = insertReceipt(homeWallet, null, "Biedronka");
        UUID homePreferred = insertRevision(homeReceipt, "BIEDRONKA_JSON", "12.00", true, true, LocalDateTime.of(2026, 11, 3, 10, 0));
        insertItem(homePreferred, "MLEKO 2%", milk, "2", "9.00");
        insertItem(homePreferred, "Bułka", null, "3", "3.00");
        UUID homeOther = insertRevision(homeReceipt, "BIEDRONKA_JSON", "100.00", true, LocalDateTime.of(2026, 11, 3, 10, 0));
        insertItem(homeOther, "MLEKO 2%", milk, "1", "100.00");

        UUID workReceipt = insertReceipt(workWallet, null, "Lidl");
        UUID workPreferred = insertRevision(workReceipt, "USER", "5.20", true, true, LocalDateTime.of(2026, 11, 30, 18, 0));
        insertItem(workPreferred, "Mleko UHT", milk, "1", "4.00");
        insertItem(workPreferred, " bułka", null, "1", "1.20");

        UUID octoberReceipt = insertReceipt(homeWallet, null, "Październik");
        UUID octoberPreferred = insertRevision(octoberReceipt, "USER", "50.00", true, true, LocalDateTime.of(2026, 10, 31, 23, 0));
        insertItem(octoberPreferred, "Mleko", milk, "10", "50.00");

        UUID strangerReceipt = insertReceipt(strangerWallet, null, "Obcy");
        UUID strangerPreferred = insertRevision(strangerReceipt, "USER", "70.00", true, true, LocalDateTime.of(2026, 11, 10, 12, 0));
        insertItem(strangerPreferred, "Mleko", milk, "7", "70.00");
        flush();
    }

    @Test
    void sumsItemsOfPreferredRevisionsPerProductInSelectedWalletsAndPeriod() {
        GetProductStatisticsResponse statistics = statisticsFacade.getProductStatistics(user,
            List.of(homeWallet, workWallet, strangerWallet), FROM, TO);

        assertThat(statistics.totalSpent()).isEqualByComparingTo("17.20");
        assertThat(statistics.products())
            .extracting(GetProductStatisticsResponse.Product::productId, GetProductStatisticsResponse.Product::purchaseCount,
                product -> plain(product.totalSpent()), product -> plain(product.quantity()),
                product -> plain(product.averageUnitPrice()), product -> plain(product.minUnitPrice()),
                product -> plain(product.maxUnitPrice()))
            .containsExactly(
                tuple(milk, 2L, "13", "3", "4.33", "4", "4.5"),
                tuple(null, 2L, "4.2", "4", "1.05", "1", "1.2"));
        assertThat(statistics.products().getFirst().name()).isEqualTo("Mleko");
        assertThat(statistics.products().get(1).name()).isIn("Bułka", "bułka");
    }

    @Test
    void countsOnlySelectedWallets() {
        GetProductStatisticsResponse statistics = statisticsFacade.getProductStatistics(user, List.of(workWallet), FROM, TO);

        assertThat(statistics.products())
            .extracting(GetProductStatisticsResponse.Product::name, product -> plain(product.totalSpent()))
            .containsExactly(tuple("Mleko", "4"), tuple("bułka", "1.2"));
        assertThat(statisticsFacade.getProductStatistics(user, List.of(), FROM, TO).products()).isEmpty();
    }

    @Test
    void rejectsPeriodEndingBeforeItStarts() {
        assertError(() -> statisticsFacade.getProductStatistics(user, List.of(homeWallet), TO, FROM),
            AppRuntimeExceptionMessages.INVALID_REQUEST);
    }

    private void insertItem(UUID revisionId, String name, UUID productId, String amount, String totalPrice) {
        jdbcTemplate.update("UPDATE receipt_item SET amount = CAST(? AS numeric), total_price = CAST(? AS numeric) WHERE id = ?",
            amount, totalPrice, insertItem(revisionId, name, productId));
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
