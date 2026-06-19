package com.accountsystem.service;

import com.accountsystem.dto.BudgetRequest;
import com.accountsystem.entity.AccountCategory;
import com.accountsystem.entity.Budget;
import com.accountsystem.entity.Transaction;
import com.accountsystem.exception.BusinessException;
import com.accountsystem.mapper.AccountCategoryMapper;
import com.accountsystem.mapper.BudgetMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class BudgetService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final BudgetMapper budgetMapper;
    private final AccountCategoryMapper categoryMapper;
    private final ExchangeRateService exchangeRateService;

    public BudgetService(BudgetMapper budgetMapper,
                         AccountCategoryMapper categoryMapper,
                         ExchangeRateService exchangeRateService) {
        this.budgetMapper = budgetMapper;
        this.categoryMapper = categoryMapper;
        this.exchangeRateService = exchangeRateService;
    }

    public List<Budget> getBudgets(Long userId, String budgetMonth) {
        String month = (budgetMonth == null || budgetMonth.isBlank())
                ? YearMonth.now().format(MONTH_FORMATTER)
                : budgetMonth;
        List<Budget> budgets = budgetMapper.findByUserAndMonth(userId, month);
        for (Budget budget : budgets) {
            enrichUsage(budget);
        }
        return budgets;
    }

    public Budget getBudget(Long id, Long userId) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }
        AccountCategory category = categoryMapper.selectById(budget.getCategoryId());
        if (category != null) {
            budget.setCategoryName(category.getName());
            budget.setCategoryIcon(category.getIcon());
            budget.setCategoryColor(category.getColor());
        }
        enrichUsage(budget);
        return budget;
    }

    @Transactional
    public Budget createBudget(Long userId, BudgetRequest request) {
        AccountCategory category = categoryMapper.selectById(request.getCategoryId());
        if (category == null || !category.getUserId().equals(userId)) {
            throw new BusinessException("分类不存在");
        }

        Long count = budgetMapper.selectCount(
                new LambdaQueryWrapper<Budget>()
                        .eq(Budget::getUserId, userId)
                        .eq(Budget::getCategoryId, request.getCategoryId())
                        .eq(Budget::getBudgetMonth, request.getBudgetMonth())
        );
        if (count > 0) {
            throw new BusinessException("该分类在该月份的预算已存在");
        }

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(request.getCategoryId());
        budget.setBudgetMonth(request.getBudgetMonth());
        budget.setAmountUsd(request.getAmountUsd());
        budgetMapper.insert(budget);

        budget.setCategoryName(category.getName());
        budget.setCategoryIcon(category.getIcon());
        budget.setCategoryColor(category.getColor());
        enrichUsage(budget);
        return budget;
    }

    @Transactional
    public Budget updateBudget(Long id, Long userId, BudgetRequest request) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }

        AccountCategory category = categoryMapper.selectById(request.getCategoryId());
        if (category == null || !category.getUserId().equals(userId)) {
            throw new BusinessException("分类不存在");
        }

        Long count = budgetMapper.selectCount(
                new LambdaQueryWrapper<Budget>()
                        .eq(Budget::getUserId, userId)
                        .eq(Budget::getCategoryId, request.getCategoryId())
                        .eq(Budget::getBudgetMonth, request.getBudgetMonth())
                        .ne(Budget::getId, id)
        );
        if (count > 0) {
            throw new BusinessException("该分类在该月份的预算已存在");
        }

        budget.setCategoryId(request.getCategoryId());
        budget.setBudgetMonth(request.getBudgetMonth());
        budget.setAmountUsd(request.getAmountUsd());
        budgetMapper.updateById(budget);

        budget.setCategoryName(category.getName());
        budget.setCategoryIcon(category.getIcon());
        budget.setCategoryColor(category.getColor());
        enrichUsage(budget);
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

    private void enrichUsage(Budget budget) {
        YearMonth month;
        try {
            month = YearMonth.parse(budget.getBudgetMonth(), MONTH_FORMATTER);
        } catch (Exception e) {
            month = YearMonth.now();
        }
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        List<Transaction> expenses = budgetMapper.findExpensesByCategory(
                budget.getUserId(), budget.getCategoryId(), start, end);

        BigDecimal usedUsd = BigDecimal.ZERO;
        for (Transaction tx : expenses) {
            BigDecimal usd;
            if (tx.getAmountUsd() != null) {
                usd = tx.getAmountUsd();
            } else {
                String currency = tx.getCurrency() != null ? tx.getCurrency() : "USD";
                ExchangeRateService.ConversionResult result =
                        exchangeRateService.convertToUsd(tx.getAmount(), currency);
                usd = result.getAmount();
            }
            usedUsd = usedUsd.add(usd);
        }
        usedUsd = usedUsd.setScale(2, RoundingMode.HALF_UP);

        BigDecimal limit = budget.getAmountUsd() == null ? BigDecimal.ZERO : budget.getAmountUsd();
        BigDecimal remaining = limit.subtract(usedUsd).setScale(2, RoundingMode.HALF_UP);

        BigDecimal usageRate;
        if (limit.compareTo(BigDecimal.ZERO) <= 0) {
            usageRate = BigDecimal.ZERO;
        } else {
            usageRate = usedUsd.multiply(new BigDecimal("100"))
                    .divide(limit, 2, RoundingMode.HALF_UP);
        }

        String status;
        if (usageRate.compareTo(new BigDecimal("100")) >= 0) {
            status = "OVER";
        } else if (usageRate.compareTo(new BigDecimal("80")) >= 0) {
            status = "WARNING";
        } else {
            status = "NORMAL";
        }

        budget.setUsedAmount(usedUsd);
        budget.setRemainingAmount(remaining);
        budget.setUsageRate(usageRate);
        budget.setStatus(status);
    }
}
