
package com.procureflow.controller;

import com.procureflow.budget.domain.Budget;
import com.procureflow.budget.service.BudgetService;
import com.procureflow.org.domain.User;
import com.procureflow.org.service.UserService;
import com.procureflow.web.dto.BudgetResponse;
import com.procureflow.web.dto.CreateBudgetRequest;
import com.procureflow.web.dto.UpdateBudgetRequest;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {

    private final BudgetService budgetService;
    private final UserService userService;

    public BudgetController(
            BudgetService budgetService,
            UserService userService
    ) {
        this.budgetService = budgetService;
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> createBudget(
            @Valid @RequestBody CreateBudgetRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        Budget budget = budgetService.create(
                request.departmentId(),
                request.fiscalYear(),
                request.allocatedAmount(),
                actor
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(budget));
    }

    @GetMapping
    public ResponseEntity<List<BudgetResponse>> getAllBudgets() {

        List<BudgetResponse> budgets = budgetService.getAll()
                .stream()
                .map(this::toResponse)
                .toList();

        return ResponseEntity.ok(budgets);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BudgetResponse> getBudget(
            @PathVariable Long id
    ) {
        Budget budget = budgetService.getById(id);

        return ResponseEntity.ok(toResponse(budget));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BudgetResponse> updateBudget(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBudgetRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        Budget budget = budgetService.updateAllocation(
                id,
                request.allocatedAmount(),
                actor
        );

        return ResponseEntity.ok(toResponse(budget));
    }

    private User getActor(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return userService.getById(userId);
    }

    private BudgetResponse toResponse(Budget budget) {

        return new BudgetResponse(
                budget.getId(),
                budget.getDepartment().getId(),
                budget.getDepartment().getName(),
                budget.getFiscalYear(),
                budget.getAllocatedAmount(),
                budget.getSpentAmount(),
                budget.getRemainingAmount()
        );
    }
}
