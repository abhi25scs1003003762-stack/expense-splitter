package com.example.splitter.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SettlementResponse(
        Long id,
        UserResponse from,
        UserResponse to,
        BigDecimal amount,
        LocalDateTime createdAt
) {}