package com.example.splitter.service;

import com.example.splitter.dto.BalanceResponse;
import com.example.splitter.dto.RecordSettlementRequest;
import com.example.splitter.dto.SettlementResponse;
import com.example.splitter.dto.TransferResponse;
import com.example.splitter.dto.UserResponse;
import com.example.splitter.entity.Expense;
import com.example.splitter.entity.ExpenseGroup;
import com.example.splitter.entity.ExpenseSplit;
import com.example.splitter.entity.Settlement;
import com.example.splitter.entity.User;
import com.example.splitter.repository.ExpenseRepository;
import com.example.splitter.repository.SettlementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BalanceService {

    private final GroupService groupService;
    private final ExpenseRepository expenseRepository;
    private final SettlementRepository settlementRepository;

    @Transactional(readOnly = true)
    public List<BalanceResponse> getBalances(String email, Long groupId) {
        ExpenseGroup group = groupService.findGroupForMember(email, groupId);
        Map<Long, BigDecimal> balances = computeBalances(group);

        return group.getMembers().stream()
                .sorted(Comparator.comparing(User::getId))
                .map(u -> new BalanceResponse(toUser(u), balances.get(u.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> getSuggestions(String email, Long groupId) {
        ExpenseGroup group = groupService.findGroupForMember(email, groupId);
        Map<Long, User> membersById = membersById(group);

        return DebtSimplifier.simplify(computeBalances(group)).stream()
                .map(t -> new TransferResponse(
                        toUser(membersById.get(t.fromUserId())),
                        toUser(membersById.get(t.toUserId())),
                        t.amount()))
                .toList();
    }

    @Transactional
    public SettlementResponse recordSettlement(String email, Long groupId, RecordSettlementRequest request) {
        ExpenseGroup group = groupService.findGroupForMember(email, groupId);
        Map<Long, User> membersById = membersById(group);

        User from = membersById.get(request.fromUserId());
        User to = membersById.get(request.toUserId());
        if (from == null || to == null) {
            throw new IllegalArgumentException("Both users must be members of the group");
        }
        if (from.getId().equals(to.getId())) {
            throw new IllegalArgumentException("A person cannot settle with themselves");
        }

        Settlement settlement = Settlement.builder()
                .group(group)
                .fromUser(from)
                .toUser(to)
                .amount(request.amount().setScale(2, RoundingMode.HALF_UP))
                .build();

        return toSettlementResponse(settlementRepository.save(settlement));
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> getSettlements(String email, Long groupId) {
        groupService.findGroupForMember(email, groupId);
        return settlementRepository.findByGroup_IdOrderByCreatedAtDesc(groupId).stream()
                .map(this::toSettlementResponse)
                .toList();
    }

    // ---------- the core calculation ----------

    private Map<Long, BigDecimal> computeBalances(ExpenseGroup group) {
        Map<Long, BigDecimal> balances = new TreeMap<>();
        for (User member : group.getMembers()) {
            balances.put(member.getId(), BigDecimal.ZERO.setScale(2));
        }

        for (Expense expense : expenseRepository.findByGroup_IdOrderByCreatedAtDesc(group.getId())) {
            // the payer put in the whole amount
            balances.merge(expense.getPaidBy().getId(), expense.getAmount(), BigDecimal::add);
            // everyone in the split owes their share
            for (ExpenseSplit split : expense.getSplits()) {
                balances.merge(split.getUser().getId(), split.getShareAmount().negate(), BigDecimal::add);
            }
        }

        for (Settlement s : settlementRepository.findByGroup_IdOrderByCreatedAtDesc(group.getId())) {
            // the person who paid is now owed less (or owes less)
            balances.merge(s.getFromUser().getId(), s.getAmount(), BigDecimal::add);
            // the person who received is now owed less
            balances.merge(s.getToUser().getId(), s.getAmount().negate(), BigDecimal::add);
        }

        return balances;
    }

    // ---------- helpers ----------

    private Map<Long, User> membersById(ExpenseGroup group) {
        return group.getMembers().stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private SettlementResponse toSettlementResponse(Settlement s) {
        return new SettlementResponse(
                s.getId(),
                toUser(s.getFromUser()),
                toUser(s.getToUser()),
                s.getAmount(),
                s.getCreatedAt());
    }

    private UserResponse toUser(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail());
    }
}