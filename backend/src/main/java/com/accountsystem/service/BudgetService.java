package com.accountsystem.service;

import com.accountsystem.dto.BudgetRequest;
import com.accountsystem.dto.BudgetResponse;
import com.accountsystem.entity.AccountCategory;
import com.accountsystem.entity.Budget;
import com.accountsystem.exception.BusinessException;
import com.accountsystem.mapper.AccountCategoryMapper;
import com.accountsystem.mapper.BudgetMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class BudgetService {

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

    public List<BudgetResponse> getBudgetsByMonth(Long userId, String budgetMonth) {
        if (budgetMonth == null || budgetMonth.isEmpty()) {
            budgetMonth = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }

        List<Map<String, Object>> rows = budgetMapper.findByUserAndMonthWithCategory(userId, budgetMonth);
        List<BudgetResponse> result = new ArrayList<>();

        YearMonth ym = YearMonth.parse(budgetMonth, DateTimeFormatter.ofPattern("yyyy-MM"));
        LocalDate startDate = ym.atDay(1);
        LocalDate endDate = ym.atEndOfMonth();

        for (Map<String, Object> row : rows) {
            BudgetResponse resp = mapToResponse(row);
            BigDecimal usedAmount = calculateUsedAmount(userId, resp.getCategoryId(), startDate, endDate);
            populateCalculatedFields(resp, usedAmount);
            result.add(resp);
        }

        return result;
    }

    public BudgetResponse getBudget(Long id, Long userId) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }

        AccountCategory category = categoryMapper.selectById(budget.getCategoryId());

        YearMonth ym = YearMonth.parse(budget.getBudgetMonth(), DateTimeFormatter.ofPattern("yyyy-MM"));
        LocalDate startDate = ym.atDay(1);
        LocalDate endDate = ym.atEndOfMonth();

        BudgetResponse resp = new BudgetResponse();
        resp.setId(budget.getId());
        resp.setUserId(budget.getUserId());
        resp.setCategoryId(budget.getCategoryId());
        resp.setCategoryName(category != null ? category.getName() : null);
        resp.setCategoryIcon(category != null ? category.getIcon() : null);
        resp.setCategoryColor(category != null ? category.getColor() : null);
        resp.setBudgetMonth(budget.getBudgetMonth());
        resp.setAmount(budget.getAmount());
        resp.setCreatedAt(budget.getCreatedAt());
        resp.setUpdatedAt(budget.getUpdatedAt());

        BigDecimal usedAmount = calculateUsedAmount(userId, budget.getCategoryId(), startDate, endDate);
        populateCalculatedFields(resp, usedAmount);

        return resp;
    }

    @Transactional
    public BudgetResponse createBudget(Long userId, BudgetRequest request) {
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
            throw new BusinessException("该分类当月预算已存在，请直接编辑");
        }

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(request.getCategoryId());
        budget.setBudgetMonth(request.getBudgetMonth());
        budget.setAmount(request.getAmount());

        budgetMapper.insert(budget);

        return getBudget(budget.getId(), userId);
    }

    @Transactional
    public BudgetResponse updateBudget(Long id, Long userId, BudgetRequest request) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }

        AccountCategory category = categoryMapper.selectById(request.getCategoryId());
        if (category == null || !category.getUserId().equals(userId)) {
            throw new BusinessException("分类不存在");
        }

        if (!budget.getCategoryId().equals(request.getCategoryId()) || !budget.getBudgetMonth().equals(request.getBudgetMonth())) {
            Long count = budgetMapper.selectCount(
                new LambdaQueryWrapper<Budget>()
                    .eq(Budget::getUserId, userId)
                    .eq(Budget::getCategoryId, request.getCategoryId())
                    .eq(Budget::getBudgetMonth, request.getBudgetMonth())
                    .ne(Budget::getId, id)
            );
            if (count > 0) {
                throw new BusinessException("该分类当月预算已存在");
            }
        }

        budget.setCategoryId(request.getCategoryId());
        budget.setBudgetMonth(request.getBudgetMonth());
        budget.setAmount(request.getAmount());

        budgetMapper.updateById(budget);

        return getBudget(budget.getId(), userId);
    }

    @Transactional
    public void deleteBudget(Long id, Long userId) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }
        budgetMapper.deleteById(id);
    }

    private BigDecimal calculateUsedAmount(Long userId, Long categoryId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> expenses = budgetMapper.findExpensesByCategoryAndMonth(userId, categoryId, startDate, endDate);
        BigDecimal totalUsd = BigDecimal.ZERO;

        for (Map<String, Object> exp : expenses) {
            BigDecimal amount = toBigDecimal(exp.get("amount"));
            String currency = (String) exp.get("currency");
            BigDecimal amountUsd = toBigDecimal(exp.get("amount_usd"));

            if (amountUsd != null && amountUsd.compareTo(BigDecimal.ZERO) > 0) {
                totalUsd = totalUsd.add(amountUsd);
            } else if (amount != null && currency != null) {
                ExchangeRateService.ConversionResult result = exchangeRateService.convertToUsd(amount, currency);
                totalUsd = totalUsd.add(result.getAmount());
            } else if (amount != null) {
                totalUsd = totalUsd.add(amount);
            }
        }

        return totalUsd.setScale(2, RoundingMode.HALF_UP);
    }

    private void populateCalculatedFields(BudgetResponse resp, BigDecimal usedAmount) {
        BigDecimal budgetAmount = resp.getAmount() != null ? resp.getAmount() : BigDecimal.ZERO;
        BigDecimal remaining = budgetAmount.subtract(usedAmount);
        BigDecimal rate = BigDecimal.ZERO;

        if (budgetAmount.compareTo(BigDecimal.ZERO) > 0) {
            rate = usedAmount.divide(budgetAmount, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
        }

        resp.setUsedAmount(usedAmount);
        resp.setRemainingAmount(remaining.setScale(2, RoundingMode.HALF_UP));
        resp.setUsageRate(rate.setScale(2, RoundingMode.HALF_UP));

        String status;
        if (rate.compareTo(new BigDecimal("100")) >= 0) {
            status = "over";
        } else if (rate.compareTo(new BigDecimal("80")) >= 0) {
            status = "warning";
        } else {
            status = "normal";
        }
        resp.setStatus(status);
    }

    private BudgetResponse mapToResponse(Map<String, Object> row) {
        BudgetResponse resp = new BudgetResponse();
        Object idVal = row.get("id");
        Object userIdVal = row.get("user_id");
        Object categoryIdVal = row.get("category_id");
        resp.setId(idVal instanceof Number ? ((Number) idVal).longValue() : null);
        resp.setUserId(userIdVal instanceof Number ? ((Number) userIdVal).longValue() : null);
        resp.setCategoryId(categoryIdVal instanceof Number ? ((Number) categoryIdVal).longValue() : null);
        resp.setCategoryName((String) row.get("category_name"));
        resp.setCategoryIcon((String) row.get("category_icon"));
        resp.setCategoryColor((String) row.get("category_color"));
        resp.setBudgetMonth((String) row.get("budget_month"));
        resp.setAmount(toBigDecimal(row.get("amount")));

        Object createdAt = row.get("created_at");
        Object updatedAt = row.get("updated_at");
        resp.setCreatedAt(toLocalDateTime(createdAt));
        resp.setUpdatedAt(toLocalDateTime(updatedAt));

        return resp;
    }

    private LocalDateTime toLocalDateTime(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDateTime) {
            return (LocalDateTime) val;
        }
        if (val instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) val).toLocalDateTime();
        }
        return null;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof BigDecimal) {
            return (BigDecimal) val;
        }
        if (val instanceof Number) {
            return new BigDecimal(val.toString());
        }
        return new BigDecimal(val.toString());
    }
}
