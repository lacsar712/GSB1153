package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.dto.BudgetRequest;
import com.accountsystem.entity.Budget;
import com.accountsystem.entity.User;
import com.accountsystem.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {
    
    private final BudgetService budgetService;
    
    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }
    
    @GetMapping
    public Result<List<Budget>> getBudgets(@AuthenticationPrincipal User currentUser,
                                           @RequestParam(required = false) Integer year,
                                           @RequestParam(required = false) Integer month) {
        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        List<Budget> budgets = budgetService.getBudgets(currentUser.getId(), y, m);
        return Result.success(budgets);
    }
    
    @GetMapping("/{id}")
    public Result<Budget> getBudget(@PathVariable Long id) {
        Budget budget = budgetService.getBudget(id);
        return Result.success(budget);
    }
    
    @PostMapping
    public Result<Budget> createBudget(@AuthenticationPrincipal User currentUser,
                                       @Valid @RequestBody BudgetRequest request) {
        Budget budget = budgetService.createBudget(currentUser.getId(), request);
        return Result.success("预算创建成功", budget);
    }
    
    @PutMapping("/{id}")
    public Result<Budget> updateBudget(@PathVariable Long id,
                                       @AuthenticationPrincipal User currentUser,
                                       @Valid @RequestBody BudgetRequest request) {
        Budget budget = budgetService.updateBudget(id, currentUser.getId(), request);
        return Result.success("预算更新成功", budget);
    }
    
    @DeleteMapping("/{id}")
    public Result<Void> deleteBudget(@PathVariable Long id,
                                     @AuthenticationPrincipal User currentUser) {
        budgetService.deleteBudget(id, currentUser.getId());
        return Result.success("预算删除成功", null);
    }
}
