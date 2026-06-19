package com.accountsystem.mapper;

import com.accountsystem.entity.Budget;
import com.accountsystem.entity.Transaction;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface BudgetMapper extends BaseMapper<Budget> {

    @Select("SELECT b.*, c.name AS category_name, c.icon AS category_icon, c.color AS category_color " +
            "FROM budgets b LEFT JOIN account_categories c ON b.category_id = c.id " +
            "WHERE b.user_id = #{userId} AND b.budget_month = #{budgetMonth} " +
            "ORDER BY c.sort_order ASC, b.created_at DESC")
    List<Budget> findByUserAndMonth(@Param("userId") Long userId,
                                    @Param("budgetMonth") String budgetMonth);

    @Select("SELECT t.* FROM transactions t " +
            "INNER JOIN account_categories c ON c.id = #{categoryId} AND t.category = c.name " +
            "WHERE t.user_id = #{userId} " +
            "AND t.type = 2 " +
            "AND t.transaction_date BETWEEN #{startDate} AND #{endDate}")
    List<Transaction> findExpensesByCategory(@Param("userId") Long userId,
                                             @Param("categoryId") Long categoryId,
                                             @Param("startDate") LocalDate startDate,
                                             @Param("endDate") LocalDate endDate);
}
