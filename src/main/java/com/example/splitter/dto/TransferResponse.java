package com.example.splitter.dto;

import java.math.BigDecimal;

public record TransferResponse(UserResponse from, UserResponse to, BigDecimal amount) {}