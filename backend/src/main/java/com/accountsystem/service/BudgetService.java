package com.accountsystem.service;

import com.accountsystem.dto.BudgetRequest;
import com.accountsystem.entity.Budget;
import com.accountsystem.entity.Transaction;
import com.accountsystem.exception.BusinessException;
import com.accountsystem.mapper.BudgetMapper;
import com.accountsystem.mapper.TransactionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class BudgetService {
    
    private final BudgetMapper budgetMapper;
    private final TransactionMapper transactionMapper;
    private final ExchangeRateService exchangeRateService;
    
    public BudgetService(BudgetMapper budgetMapper,
                        TransactionMapper transactionMapper,
                        ExchangeRateService exchangeRateService) {
        this.budgetMapper = budgetMapper;
        this.transactionMapper = transactionMapper;
        this.exchangeRateService = exchangeRateService;
    }
    
    public List<Budget> getBudgets(Long userId, Integer year, Integer month) {
        LambdaQueryWrapper<Budget> wrapper = new LambdaQueryWrapper<Budget>()
                .eq(Budget::getUserId, userId)
                .eq(Budget::getBudgetYear, year)
                .eq(Budget::getBudgetMonth, month)
                .orderByDesc(Budget::getCreatedAt);
        
        List<Budget> budgets = budgetMapper.selectList(wrapper);
        
        for (Budget budget : budgets) {
            calculateBudgetStats(budget, userId);
        }
        
        return budgets;
    }
    
    public Budget getBudget(Long id) {
        Budget budget = budgetMapper.selectById(id);
        if (budget != null) {
            calculateBudgetStats(budget, budget.getUserId());
        }
        return budget;
    }
    
    @Transactional
    public Budget createBudget(Long userId, BudgetRequest request) {
        Long count = budgetMapper.selectCount(
            new LambdaQueryWrapper<Budget>()
                .eq(Budget::getUserId, userId)
                .eq(Budget::getCategory, request.getCategory())
                .eq(Budget::getBudgetYear, request.getBudgetYear())
                .eq(Budget::getBudgetMonth, request.getBudgetMonth())
        );
        if (count > 0) {
            throw new BusinessException("该分类本月预算已存在");
        }
        
        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategory(request.getCategory());
        budget.setBudgetLimit(request.getBudgetLimit());
        budget.setBudgetYear(request.getBudgetYear());
        budget.setBudgetMonth(request.getBudgetMonth());
        
        budgetMapper.insert(budget);
        calculateBudgetStats(budget, userId);
        return budget;
    }
    
    @Transactional
    public Budget updateBudget(Long id, Long userId, BudgetRequest request) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }
        
        Long count = budgetMapper.selectCount(
            new LambdaQueryWrapper<Budget>()
                .eq(Budget::getUserId, userId)
                .eq(Budget::getCategory, request.getCategory())
                .eq(Budget::getBudgetYear, request.getBudgetYear())
                .eq(Budget::getBudgetMonth, request.getBudgetMonth())
                .ne(Budget::getId, id)
        );
        if (count > 0) {
            throw new BusinessException("该分类本月预算已存在");
        }
        
        budget.setCategory(request.getCategory());
        budget.setBudgetLimit(request.getBudgetLimit());
        budget.setBudgetYear(request.getBudgetYear());
        budget.setBudgetMonth(request.getBudgetMonth());
        
        budgetMapper.updateById(budget);
        calculateBudgetStats(budget, userId);
        return budget;
    }
    
    @Transactional
    public void deleteBudget(Long id, Long userId) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }
        budgetMapper.deleteById(id);
    }
    
    private void calculateBudgetStats(Budget budget, Long userId) {
        BigDecimal usedAmount = calculateMonthlyUsedAmount(
            userId,
            budget.getCategory(),
            budget.getBudgetYear(),
            budget.getBudgetMonth()
        );
        
        budget.setUsedAmount(usedAmount);
        budget.setRemainingAmount(budget.getBudgetLimit().subtract(usedAmount));
        
        BigDecimal usageRate = BigDecimal.ZERO;
        if (budget.getBudgetLimit().compareTo(BigDecimal.ZERO) > 0) {
            usageRate = usedAmount.divide(budget.getBudgetLimit(), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
        }
        budget.setUsageRate(usageRate);
    }
    
    private BigDecimal calculateMonthlyUsedAmount(Long userId, String category, Integer year, Integer month) {
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        
        LambdaQueryWrapper<Transaction> wrapper = new LambdaQueryWrapper<Transaction>()
                .eq(Transaction::getUserId, userId)
                .eq(Transaction::getType, 2)
                .eq(Transaction::getCategory, category)
                .between(Transaction::getTransactionDate, startDate, endDate);
        
        List<Transaction> transactions = transactionMapper.selectList(wrapper);
        
        BigDecimal totalUsd = BigDecimal.ZERO;
        for (Transaction tx : transactions) {
            if (tx.getAmountUsd() != null) {
                totalUsd = totalUsd.add(tx.getAmountUsd());
            } else if (tx.getAmount() != null && tx.getCurrency() != null) {
                ExchangeRateService.ConversionResult result = 
                    exchangeRateService.convertToUsd(tx.getAmount(), tx.getCurrency());
                totalUsd = totalUsd.add(result.getAmount());
            }
        }
        
        return totalUsd.setScale(2, RoundingMode.HALF_UP);
    }
}
