package com.example.splitter.controller;

import com.example.splitter.dto.BalanceResponse;
import com.example.splitter.dto.RecordSettlementRequest;
import com.example.splitter.dto.SettlementResponse;
import com.example.splitter.dto.TransferResponse;
import com.example.splitter.service.BalanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}")
@RequiredArgsConstructor
public class BalanceController {

    private final BalanceService balanceService;

    @GetMapping("/balances")
    public ResponseEntity<List<BalanceResponse>> balances(Authentication auth, @PathVariable Long groupId) {
        return ResponseEntity.ok(balanceService.getBalances(auth.getName(), groupId));
    }

    @GetMapping("/settle-suggestions")
    public ResponseEntity<List<TransferResponse>> suggestions(Authentication auth, @PathVariable Long groupId) {
        return ResponseEntity.ok(balanceService.getSuggestions(auth.getName(), groupId));
    }

    @PostMapping("/settlements")
    public ResponseEntity<SettlementResponse> settle(Authentication auth,
                                                     @PathVariable Long groupId,
                                                     @Valid @RequestBody RecordSettlementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(balanceService.recordSettlement(auth.getName(), groupId, request));
    }

    @GetMapping("/settlements")
    public ResponseEntity<List<SettlementResponse>> settlements(Authentication auth, @PathVariable Long groupId) {
        return ResponseEntity.ok(balanceService.getSettlements(auth.getName(), groupId));
    }
}