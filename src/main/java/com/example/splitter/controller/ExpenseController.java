package com.example.splitter.controller;

import com.example.splitter.dto.AddExpenseRequest;
import com.example.splitter.dto.ExpenseResponse;
import com.example.splitter.service.ExpenseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;

    @PostMapping
    public ResponseEntity<ExpenseResponse> add(Authentication auth,
                                               @PathVariable Long groupId,
                                               @Valid @RequestBody AddExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(expenseService.addExpense(auth.getName(), groupId, request));
    }

    @GetMapping
    public ResponseEntity<List<ExpenseResponse>> list(Authentication auth, @PathVariable Long groupId) {
        return ResponseEntity.ok(expenseService.getGroupExpenses(auth.getName(), groupId));
    }
}