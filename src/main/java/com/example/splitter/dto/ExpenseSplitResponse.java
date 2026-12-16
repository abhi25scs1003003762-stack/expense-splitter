package com.example.splitter.dto;

import java.math.BigDecimal;

public record ExpenseSplitResponse(UserResponse user, BigDecimal shareAmount) {}