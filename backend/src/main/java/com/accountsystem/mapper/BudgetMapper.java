package com.accountsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.accountsystem.entity.Budget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface BudgetMapper extends BaseMapper<Budget> {
    
    @Select("SELECT COALESCE(SUM(amount_usd), 0) FROM transactions " +
            "WHERE user_id = #{userId} AND type = 2 AND category = #{category} " +
            "AND YEAR(transaction_date) = #{year} AND MONTH(transaction_date) = #{month}")
    BigDecimal getMonthlyUsedAmount(@Param("userId") Long userId,
                                    @Param("category") String category,
                                    @Param("year") Integer year,
                                    @Param("month") Integer month);
}
