package com.example.splitter.dto;

import com.example.splitter.entity.SplitType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ExpenseResponse(
        Long id,
        String description,
        BigDecimal amount,
        String category,
        SplitType splitType,
        UserResponse paidBy,
        List<ExpenseSplitResponse> splits,
        LocalDateTime createdAt
) {}