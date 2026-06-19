package com.accountsystem.service;

import com.accountsystem.mapper.AccountMapper;
import com.accountsystem.mapper.TransactionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatisticsService {
    
    private final TransactionMapper transactionMapper;
    private final AccountMapper accountMapper;
    
    public StatisticsService(TransactionMapper transactionMapper, AccountMapper accountMapper) {
        this.transactionMapper = transactionMapper;
        this.accountMapper = accountMapper;
    }
    
    /**
     * 获取统计概览
     */
    public Map<String, Object> getOverview(Long userId) {
        Map<String, Object> result = new HashMap<>();
        
        // 总收入
        BigDecimal totalIncome = transactionMapper.sumAmountByType(userId, 1);
        result.put("totalIncome", totalIncome);
        
        // 总支出
        BigDecimal totalExpense = transactionMapper.sumAmountByType(userId, 2);
        result.put("totalExpense", totalExpense);
        
        // 净资产（总余额）
        BigDecimal totalBalance = totalIncome.subtract(totalExpense);
        result.put("totalBalance", totalBalance);
        
        // 账户数量
        Long accountCount = accountMapper.selectCount(
            new LambdaQueryWrapper<com.accountsystem.entity.Account>()
                .eq(com.accountsystem.entity.Account::getUserId, userId)
        );
        result.put("accountCount", accountCount);
        
        // 本月收入
        LocalDate now = LocalDate.now();
        LocalDate monthStart = now.withDayOfMonth(1);
        BigDecimal monthIncome = transactionMapper.sumAmountByTypeAndDateRange(userId, 1, monthStart, now);
        result.put("monthIncome", monthIncome);
        
        // 本月支出
        BigDecimal monthExpense = transactionMapper.sumAmountByTypeAndDateRange(userId, 2, monthStart, now);
        result.put("monthExpense", monthExpense);
        
        return result;
    }
    
    /**
     * 按分类统计
     */
    public Map<String, Object> getByCategory(Long userId, Integer type) {
        Map<String, Object> result = new HashMap<>();
        
        List<Map<String, Object>> categoryStats = transactionMapper.sumByCategory(userId, type);
        result.put("categories", categoryStats);
        
        // 计算总额
        BigDecimal total = categoryStats.stream()
            .map(m -> (BigDecimal) m.get("total"))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        result.put("total", total);
        
        return result;
    }
    
    /**
     * 按月统计（最近N个月）
     */
    public List<Map<String, Object>> getMonthlyStats(Long userId, int months) {
        LocalDate startDate = LocalDate.now().minusMonths(months - 1).withDayOfMonth(1);
        return transactionMapper.getMonthlyStats(userId, startDate);
    }
    
    /**
     * 按日期范围统计
     */
    public Map<String, Object> getByDateRange(Long userId, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> result = new HashMap<>();
        
        BigDecimal income = transactionMapper.sumAmountByTypeAndDateRange(userId, 1, startDate, endDate);
        BigDecimal expense = transactionMapper.sumAmountByTypeAndDateRange(userId, 2, startDate, endDate);
        
        result.put("totalIncome", income);
        result.put("totalExpense", expense);
        result.put("balance", income.subtract(expense));
        result.put("startDate", startDate);
        result.put("endDate", endDate);
        
        return result;
    }
}
