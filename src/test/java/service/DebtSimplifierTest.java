package com.example.splitter.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DebtSimplifierTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void whenEveryoneIsSettled_noTransfersNeeded() {
        Map<Long, BigDecimal> balances = Map.of(1L, bd("0.00"), 2L, bd("0.00"));

        assertThat(DebtSimplifier.simplify(balances)).isEmpty();
    }

    @Test
    void oneCreditorTwoDebtors_biggestDebtorPaysFirst() {
        Map<Long, BigDecimal> balances = Map.of(
                1L, bd("500.00"),
                2L, bd("-100.00"),
                3L, bd("-400.00"));

        List<DebtSimplifier.Transfer> result = DebtSimplifier.simplify(balances);

        assertThat(result).containsExactly(
                new DebtSimplifier.Transfer(3L, 1L, bd("400.00")),
                new DebtSimplifier.Transfer(2L, 1L, bd("100.00")));
    }

    @Test
    void oneDebtorTwoCreditors_debtorPaysBoth() {
        Map<Long, BigDecimal> balances = Map.of(
                1L, bd("300.00"),
                2L, bd("200.00"),
                3L, bd("-500.00"));

        List<DebtSimplifier.Transfer> result = DebtSimplifier.simplify(balances);

        assertThat(result).containsExactly(
                new DebtSimplifier.Transfer(3L, 1L, bd("300.00")),
                new DebtSimplifier.Transfer(3L, 2L, bd("200.00")));
    }

    @Test
    void realisticGroup_applyingTransfersClearsEveryBalance() {
        Map<Long, BigDecimal> balances = new HashMap<>();
        balances.put(1L, bd("466.66"));
        balances.put(2L, bd("-133.33"));
        balances.put(3L, bd("-333.33"));

        List<DebtSimplifier.Transfer> transfers = DebtSimplifier.simplify(balances);

        Map<Long, BigDecimal> after = new HashMap<>(balances);
        for (DebtSimplifier.Transfer t : transfers) {
            after.merge(t.fromUserId(), t.amount(), BigDecimal::add);
            after.merge(t.toUserId(), t.amount().negate(), BigDecimal::add);
        }

        after.values().forEach(v -> assertThat(v).isEqualByComparingTo("0"));
    }

    @Test
    void fiveFriends_neverMoreThanNMinusOneTransfers() {
        Map<Long, BigDecimal> balances = Map.of(
                1L, bd("300.00"),
                2L, bd("200.00"),
                3L, bd("-150.00"),
                4L, bd("-250.00"),
                5L, bd("-100.00"));

        List<DebtSimplifier.Transfer> transfers = DebtSimplifier.simplify(balances);

        assertThat(transfers.size()).isLessThanOrEqualTo(4);
        assertThat(transfers).allSatisfy(t -> assertThat(t.amount()).isPositive());
    }
}