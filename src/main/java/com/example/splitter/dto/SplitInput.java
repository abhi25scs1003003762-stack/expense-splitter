package com.example.splitter.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SplitInput(
        @NotNull Long userId,
        BigDecimal value
) {}