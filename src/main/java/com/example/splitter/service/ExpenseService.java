package com.example.splitter.service;

import com.example.splitter.dto.AddExpenseRequest;
import com.example.splitter.dto.ExpenseResponse;
import com.example.splitter.dto.ExpenseSplitResponse;
import com.example.splitter.dto.SplitInput;
import com.example.splitter.dto.UserResponse;
import com.example.splitter.entity.Expense;
import com.example.splitter.entity.ExpenseGroup;
import com.example.splitter.entity.ExpenseSplit;
import com.example.splitter.entity.SplitType;
import com.example.splitter.entity.User;
import com.example.splitter.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;

    @Transactional
    public ExpenseResponse addExpense(String requesterEmail, Long groupId, AddExpenseRequest request) {
        ExpenseGroup group = groupService.findGroupForMember(requesterEmail, groupId);

        Map<Long, User> membersById = group.getMembers().stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        User payer = membersById.get(request.paidById());
        if (payer == null) {
            throw new IllegalArgumentException("The payer must be a member of the group");
        }

        Set<Long> seen = new HashSet<>();
        for (SplitInput input : request.splits()) {
            if (!membersById.containsKey(input.userId())) {
                throw new IllegalArgumentException("User " + input.userId() + " is not a member of this group");
            }
            if (!seen.add(input.userId())) {
                throw new IllegalArgumentException("User " + input.userId() + " is listed more than once");
            }
        }

        BigDecimal total = request.amount().setScale(2, RoundingMode.HALF_UP);
        List<BigDecimal> shares = calculateShares(request.splitType(), total, request.splits());

        Expense expense = Expense.builder()
                .group(group)
                .description(request.description().trim())
                .amount(total)
                .paidBy(payer)
                .splitType(request.splitType())
                .category(request.category())
                .build();

        for (int i = 0; i < request.splits().size(); i++) {
            User user = membersById.get(request.splits().get(i).userId());
            expense.getSplits().add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(user)
                    .shareAmount(shares.get(i))
                    .build());
        }

        return toResponse(expenseRepository.save(expense));
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> getGroupExpenses(String requesterEmail, Long groupId) {
        groupService.findGroupForMember(requesterEmail, groupId);
        return expenseRepository.findByGroup_IdOrderByCreatedAtDesc(groupId).stream()
                .map(this::toResponse)
                .toList();
    }

    // ---------- split logic ----------

    private List<BigDecimal> calculateShares(SplitType type, BigDecimal total, List<SplitInput> inputs) {
        int n = inputs.size();
        List<BigDecimal> shares = new ArrayList<>();

        switch (type) {
            case EQUAL -> {
                BigDecimal base = total.divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);
                for (int i = 0; i < n; i++) {
                    shares.add(base);
                }
            }
            case EXACT -> {
                for (SplitInput input : inputs) {
                    if (input.value() == null || input.value().signum() <= 0) {
                        throw new IllegalArgumentException("Each person needs an amount greater than 0");
                    }
                    shares.add(input.value().setScale(2, RoundingMode.HALF_UP));
                }
                BigDecimal sum = sumOf(shares);
                if (sum.compareTo(total) != 0) {
                    throw new IllegalArgumentException(
                            "Exact amounts must add up to " + total + " but they add up to " + sum);
                }
            }
            case PERCENTAGE -> {
                BigDecimal percentSum = BigDecimal.ZERO;
                for (SplitInput input : inputs) {
                    if (input.value() == null || input.value().signum() <= 0) {
                        throw new IllegalArgumentException("Each person needs a percentage greater than 0");
                    }
                    percentSum = percentSum.add(input.value());
                    shares.add(total.multiply(input.value())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.DOWN));
                }
                if (percentSum.compareTo(BigDecimal.valueOf(100)) != 0) {
                    throw new IllegalArgumentException("Percentages must add up to 100 but they add up to " + percentSum);
                }
            }
        }

        // Hand out any leftover paise, one at a time, to the first people
        int extraPaise = total.subtract(sumOf(shares)).movePointRight(2).intValueExact();
        for (int i = 0; i < extraPaise; i++) {
            shares.set(i, shares.get(i).add(new BigDecimal("0.01")));
        }
        return shares;
    }

    private BigDecimal sumOf(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ---------- converting to response ----------

    private ExpenseResponse toResponse(Expense e) {
        List<ExpenseSplitResponse> splits = e.getSplits().stream()
                .map(s -> new ExpenseSplitResponse(toUser(s.getUser()), s.getShareAmount()))
                .toList();
        return new ExpenseResponse(
                e.getId(),
                e.getDescription(),
                e.getAmount(),
                e.getCategory(),
                e.getSplitType(),
                toUser(e.getPaidBy()),
                splits,
                e.getCreatedAt());
    }

    private UserResponse toUser(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail());
    }
}