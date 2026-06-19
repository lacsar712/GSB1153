package com.accountsystem.service;

import com.accountsystem.dto.BudgetRequest;
import com.accountsystem.dto.BudgetVO;
import com.accountsystem.entity.AccountCategory;
import com.accountsystem.entity.Budget;
import com.accountsystem.exception.BusinessException;
import com.accountsystem.mapper.AccountCategoryMapper;
import com.accountsystem.mapper.BudgetMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class BudgetService {

    private final BudgetMapper budgetMapper;
    private final AccountCategoryMapper categoryMapper;

    public BudgetService(BudgetMapper budgetMapper, AccountCategoryMapper categoryMapper) {
        this.budgetMapper = budgetMapper;
        this.categoryMapper = categoryMapper;
    }

    public List<BudgetVO> getBudgets(Long userId, String budgetMonth) {
        if (budgetMonth == null || budgetMonth.isEmpty()) {
            budgetMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }

        List<Budget> budgets = budgetMapper.findByUserIdAndMonthWithCategory(userId, budgetMonth);
        List<BudgetVO> result = new ArrayList<>();

        for (Budget budget : budgets) {
            BudgetVO vo = convertToVO(budget, userId);
            result.add(vo);
        }

        return result;
    }

    public BudgetVO getBudget(Long id, Long userId) {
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
        return convertToVO(budget, userId);
    }

    @Transactional
    public BudgetVO createBudget(Long userId, BudgetRequest request) {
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
            throw new BusinessException("该分类当月预算已存在");
        }

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(request.getCategoryId());
        budget.setBudgetMonth(request.getBudgetMonth());
        budget.setBudgetLimit(request.getBudgetLimit());

        budgetMapper.insert(budget);

        budget.setCategoryName(category.getName());
        budget.setCategoryIcon(category.getIcon());
        budget.setCategoryColor(category.getColor());

        return convertToVO(budget, userId);
    }

    @Transactional
    public BudgetVO updateBudget(Long id, Long userId, BudgetRequest request) {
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
        budget.setBudgetLimit(request.getBudgetLimit());

        budgetMapper.updateById(budget);

        budget.setCategoryName(category.getName());
        budget.setCategoryIcon(category.getIcon());
        budget.setCategoryColor(category.getColor());

        return convertToVO(budget, userId);
    }

    @Transactional
    public void deleteBudget(Long id, Long userId) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getUserId().equals(userId)) {
            throw new BusinessException("预算不存在");
        }
        budgetMapper.deleteById(id);
    }

    private BudgetVO convertToVO(Budget budget, Long userId) {
        BudgetVO vo = new BudgetVO();
        BeanUtils.copyProperties(budget, vo);

        BigDecimal usedAmount = budgetMapper.sumMonthExpenseByCategory(
            userId, budget.getCategoryId(), budget.getBudgetMonth());
        if (usedAmount == null) {
            usedAmount = BigDecimal.ZERO;
        }

        BigDecimal remaining = budget.getBudgetLimit().subtract(usedAmount);
        BigDecimal rate = BigDecimal.ZERO;
        if (budget.getBudgetLimit().compareTo(BigDecimal.ZERO) > 0) {
            rate = usedAmount.divide(budget.getBudgetLimit(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
        }

        String status;
        if (rate.compareTo(new BigDecimal("100")) >= 0) {
            status = "overspent";
        } else if (rate.compareTo(new BigDecimal("80")) >= 0) {
            status = "warning";
        } else {
            status = "normal";
        }

        vo.setUsedAmount(usedAmount.setScale(2, RoundingMode.HALF_UP));
        vo.setRemainingAmount(remaining.setScale(2, RoundingMode.HALF_UP));
        vo.setUsageRate(rate.setScale(2, RoundingMode.HALF_UP));
        vo.setStatus(status);

        return vo;
    }
}
