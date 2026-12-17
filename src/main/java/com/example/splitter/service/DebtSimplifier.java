package com.example.splitter.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public final class DebtSimplifier {

    private DebtSimplifier() {
    }

    /** "fromUserId should pay toUserId this amount" */
    public record Transfer(Long fromUserId, Long toUserId, BigDecimal amount) {
    }

    private record Entry(Long userId, BigDecimal amount) {
    }

    // Largest amount first. If amounts are equal, the smaller user id goes first.
    private static final Comparator<Entry> LARGEST_FIRST =
            Comparator.comparing(Entry::amount, Comparator.reverseOrder())
                    .thenComparing(Entry::userId);

    /**
     * balances: userId -> balance
     *   positive = is owed money, negative = owes money
     */
    public static List<Transfer> simplify(Map<Long, BigDecimal> balances) {
        PriorityQueue<Entry> creditors = new PriorityQueue<>(LARGEST_FIRST);
        PriorityQueue<Entry> debtors = new PriorityQueue<>(LARGEST_FIRST);

        for (Map.Entry<Long, BigDecimal> e : balances.entrySet()) {
            int sign = e.getValue().signum();
            if (sign > 0) {
                creditors.add(new Entry(e.getKey(), e.getValue()));
            } else if (sign < 0) {
                debtors.add(new Entry(e.getKey(), e.getValue().negate()));
            }
        }

        List<Transfer> transfers = new ArrayList<>();

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Entry credit = creditors.poll();
            Entry debt = debtors.poll();

            BigDecimal amount = credit.amount().min(debt.amount());
            transfers.add(new Transfer(debt.userId(), credit.userId(), amount));

            BigDecimal creditLeft = credit.amount().subtract(amount);
            BigDecimal debtLeft = debt.amount().subtract(amount);

            if (creditLeft.signum() > 0) {
                creditors.add(new Entry(credit.userId(), creditLeft));
            }
            if (debtLeft.signum() > 0) {
                debtors.add(new Entry(debt.userId(), debtLeft));
            }
        }

        return transfers;
    }
}