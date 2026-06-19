package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.dto.BudgetRequest;
import com.accountsystem.dto.BudgetVO;
import com.accountsystem.entity.User;
import com.accountsystem.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public Result<List<BudgetVO>> getBudgets(@AuthenticationPrincipal User currentUser,
                                              @RequestParam(required = false) String month) {
        List<BudgetVO> budgets = budgetService.getBudgets(currentUser.getId(), month);
        return Result.success(budgets);
    }

    @GetMapping("/{id}")
    public Result<BudgetVO> getBudget(@PathVariable Long id,
                                       @AuthenticationPrincipal User currentUser) {
        BudgetVO budget = budgetService.getBudget(id, currentUser.getId());
        return Result.success(budget);
    }

    @PostMapping
    public Result<BudgetVO> createBudget(@AuthenticationPrincipal User currentUser,
                                          @Valid @RequestBody BudgetRequest request) {
        BudgetVO budget = budgetService.createBudget(currentUser.getId(), request);
        return Result.success("预算创建成功", budget);
    }

    @PutMapping("/{id}")
    public Result<BudgetVO> updateBudget(@PathVariable Long id,
                                          @AuthenticationPrincipal User currentUser,
                                          @Valid @RequestBody BudgetRequest request) {
        BudgetVO budget = budgetService.updateBudget(id, currentUser.getId(), request);
        return Result.success("预算更新成功", budget);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteBudget(@PathVariable Long id,
                                      @AuthenticationPrincipal User currentUser) {
        budgetService.deleteBudget(id, currentUser.getId());
        return Result.success("预算删除成功", null);
    }
}
