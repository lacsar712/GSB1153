package com.accountsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.accountsystem.entity.Budget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface BudgetMapper extends BaseMapper<Budget> {

    @Select("SELECT t.amount, t.currency, t.amount_usd " +
            "FROM transactions t " +
            "INNER JOIN accounts a ON t.account_id = a.id " +
            "WHERE t.user_id = #{userId} " +
            "AND a.category_id = #{categoryId} " +
            "AND t.type = 2 " +
            "AND t.transaction_date BETWEEN #{startDate} AND #{endDate}")
    List<Map<String, Object>> findExpensesByCategoryAndMonth(@Param("userId") Long userId,
                                                             @Param("categoryId") Long categoryId,
                                                             @Param("startDate") LocalDate startDate,
                                                             @Param("endDate") LocalDate endDate);

    @Select("SELECT b.*, c.name as category_name, c.icon as category_icon, c.color as category_color " +
            "FROM budgets b " +
            "LEFT JOIN account_categories c ON b.category_id = c.id " +
            "WHERE b.user_id = #{userId} AND b.budget_month = #{budgetMonth} " +
            "ORDER BY c.sort_order ASC, b.created_at ASC")
    List<Map<String, Object>> findByUserAndMonthWithCategory(@Param("userId") Long userId,
                                                              @Param("budgetMonth") String budgetMonth);
}
