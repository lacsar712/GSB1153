package com.accountsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.accountsystem.entity.Budget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface BudgetMapper extends BaseMapper<Budget> {

    @Select("SELECT b.*, c.name as category_name, c.icon as category_icon, c.color as category_color " +
            "FROM budgets b LEFT JOIN account_categories c ON b.category_id = c.id " +
            "WHERE b.user_id = #{userId} AND b.budget_month = #{budgetMonth} " +
            "ORDER BY c.sort_order ASC, b.created_at ASC")
    List<Budget> findByUserIdAndMonthWithCategory(@Param("userId") Long userId,
                                                   @Param("budgetMonth") String budgetMonth);

    @Select("SELECT COALESCE(SUM(COALESCE(t.amount_usd, t.amount / 7.20)), 0) " +
            "FROM transactions t " +
            "LEFT JOIN accounts a ON t.account_id = a.id " +
            "WHERE t.user_id = #{userId} AND t.type = 2 " +
            "AND a.category_id = #{categoryId} " +
            "AND DATE_FORMAT(t.transaction_date, '%Y-%m') = #{budgetMonth}")
    BigDecimal sumMonthExpenseByCategory(@Param("userId") Long userId,
                                          @Param("categoryId") Long categoryId,
                                          @Param("budgetMonth") String budgetMonth);
}
