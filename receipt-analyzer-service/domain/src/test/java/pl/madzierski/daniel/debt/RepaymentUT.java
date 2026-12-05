package pl.madzierski.daniel.debt;

import org.junit.jupiter.api.Test;
import pl.madzierski.daniel.debt.model.IncomingTransaction;
import pl.madzierski.daniel.debt.model.RepaymentAllocation;
import pl.madzierski.daniel.debt.model.RepaymentKind;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepaymentUT {

    private static final UUID DEBT = UUID.randomUUID();

    @Test
    void onlyCashChangesWalletBalance() {
        assertThat(repayment(RepaymentKind.CASH, null, null, "30.00").walletBalanceChange()).isEqualByComparingTo("30.00");
        assertThat(repayment(RepaymentKind.PURCHASE, UUID.randomUUID(), null, "30.00").walletBalanceChange()).isEqualByComparingTo("0");
        assertThat(repayment(RepaymentKind.TRANSFER, null, UUID.randomUUID(), "30.00").walletBalanceChange()).isEqualByComparingTo("0");
        assertThat(repayment(RepaymentKind.OTHER, null, null, "30.00").walletBalanceChange()).isEqualByComparingTo("0");
    }

    @Test
    void allocationsMustAddUpToTheAmount() {
        assertThatThrownBy(() -> Repayment.create(UUID.randomUUID(), UUID.randomUUID(), LocalDate.now(), new BigDecimal("30.00"),
            RepaymentKind.CASH, null, null, null, List.of(new RepaymentAllocation(DEBT, new BigDecimal("20.00"))),
            new UserQuery(UUID.randomUUID())))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.REPAYMENT_ALLOCATION_INVALID);
    }

    @Test
    void transferNeedsTransactionAndOnlyPurchaseHasCategory() {
        assertThatThrownBy(() -> repayment(RepaymentKind.TRANSFER, null, null, "30.00"))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.REPAYMENT_INVALID);
        assertThatThrownBy(() -> repayment(RepaymentKind.CASH, UUID.randomUUID(), null, "30.00"))
            .isInstanceOf(AppIllegalStateException.class)
            .hasFieldOrPropertyWithValue("type", AppIllegalStateExceptionMessages.REPAYMENT_INVALID);
    }

    @Test
    void allocationsMustTakeEachDebtOnce() {
        UUID other = UUID.randomUUID();

        assertThat(Repayment.hasDistinctDebts(List.of(allocation(DEBT, "10.00"), allocation(other, "5.00")))).isTrue();
        assertThat(Repayment.hasDistinctDebts(List.of(allocation(DEBT, "10.00"), allocation(DEBT, "5.00")))).isFalse();
        assertThat(Repayment.allocationsAddUpTo(new BigDecimal("15.00"), List.of(allocation(DEBT, "10.00"), allocation(other, "5.00"))))
            .isTrue();
    }

    @Test
    void kindDecidesWhetherCategoryAndTransactionAreAccepted() {
        UUID id = UUID.randomUUID();

        assertThat(RepaymentKind.PURCHASE.accepts(id, null)).isTrue();
        assertThat(RepaymentKind.TRANSFER.accepts(null, id)).isTrue();
        assertThat(RepaymentKind.TRANSFER.accepts(id, id)).isFalse();
        assertThat(RepaymentKind.CASH.accepts(null, id)).isFalse();
        assertThat(RepaymentKind.OTHER.accepts(null, null)).isTrue();
    }

    @Test
    void incomingTransactionCoversRepaymentOfItsWalletUpToItsAmount() {
        UUID wallet = UUID.randomUUID();
        IncomingTransaction blik = new IncomingTransaction(UUID.randomUUID(), wallet, new BigDecimal("60.00"), false);

        assertThat(blik.canCover(wallet, new BigDecimal("15.00"))).isTrue();
        assertThat(blik.canCover(wallet, new BigDecimal("60.00"))).isTrue();
        assertThat(blik.canCover(wallet, new BigDecimal("60.01"))).isFalse();
        assertThat(blik.canCover(UUID.randomUUID(), new BigDecimal("15.00"))).isFalse();
        assertThat(new IncomingTransaction(UUID.randomUUID(), wallet, new BigDecimal("-60.00"), false).canCover(wallet, BigDecimal.TEN))
            .isFalse();
        assertThat(new IncomingTransaction(UUID.randomUUID(), wallet, new BigDecimal("60.00"), true).canCover(wallet, BigDecimal.TEN))
            .isFalse();
    }

    private static RepaymentAllocation allocation(UUID debtId, String amount) {
        return new RepaymentAllocation(debtId, new BigDecimal(amount));
    }

    private static Repayment repayment(RepaymentKind kind, UUID categoryId, UUID transactionId, String amount) {
        return Repayment.create(UUID.randomUUID(), UUID.randomUUID(), LocalDate.now(), new BigDecimal(amount), kind, " opis ", categoryId,
            transactionId, List.of(new RepaymentAllocation(DEBT, new BigDecimal(amount))), new UserQuery(UUID.randomUUID()));
    }
}
