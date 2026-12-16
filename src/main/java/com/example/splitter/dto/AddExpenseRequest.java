package com.example.splitter.dto;

import com.example.splitter.entity.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record AddExpenseRequest(
        @NotBlank String description,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull Long paidById,
        @NotNull SplitType splitType,
        String category,
        @NotEmpty @Valid List<SplitInput> splits
) {}