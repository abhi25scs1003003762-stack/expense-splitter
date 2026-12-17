package com.example.splitter.dto;

import java.math.BigDecimal;

public record BalanceResponse(UserResponse user, BigDecimal balance) {}