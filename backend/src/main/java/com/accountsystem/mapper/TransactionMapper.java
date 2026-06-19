package com.accountsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.accountsystem.entity.Transaction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface TransactionMapper extends BaseMapper<Transaction> {
    
    @Select("SELECT t.*, a.name as account_name, a.currency as account_currency " +
            "FROM transactions t LEFT JOIN accounts a ON t.account_id = a.id " +
            "WHERE t.user_id = #{userId} " +
            "ORDER BY t.transaction_date DESC, t.created_at DESC")
    List<Transaction> findByUserIdWithAccount(Long userId);
    
    @Select("SELECT t.*, a.name as account_name, a.currency as account_currency " +
            "FROM transactions t LEFT JOIN accounts a ON t.account_id = a.id " +
            "WHERE t.account_id = #{accountId} " +
            "ORDER BY t.transaction_date DESC, t.created_at DESC")
    List<Transaction> findByAccountIdWithDetails(Long accountId);
    
    @Select("SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE user_id = #{userId} AND type = #{type}")
    BigDecimal sumAmountByType(@Param("userId") Long userId, @Param("type") Integer type);
    
    @Select("SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE user_id = #{userId} AND type = #{type} " +
            "AND transaction_date BETWEEN #{startDate} AND #{endDate}")
    BigDecimal sumAmountByTypeAndDateRange(@Param("userId") Long userId, 
                                           @Param("type") Integer type,
                                           @Param("startDate") LocalDate startDate,
                                           @Param("endDate") LocalDate endDate);
    
    @Select("SELECT category, COALESCE(SUM(amount), 0) as total " +
            "FROM transactions WHERE user_id = #{userId} AND type = #{type} " +
            "GROUP BY category ORDER BY total DESC")
    List<Map<String, Object>> sumByCategory(@Param("userId") Long userId, @Param("type") Integer type);
    
    @Select("SELECT DATE_FORMAT(transaction_date, '%Y-%m') as month, " +
            "COALESCE(SUM(CASE WHEN type = 1 THEN amount ELSE 0 END), 0) as income, " +
            "COALESCE(SUM(CASE WHEN type = 2 THEN amount ELSE 0 END), 0) as expense " +
            "FROM transactions WHERE user_id = #{userId} " +
            "AND transaction_date >= #{startDate} " +
            "GROUP BY DATE_FORMAT(transaction_date, '%Y-%m') " +
            "ORDER BY month")
    List<Map<String, Object>> getMonthlyStats(@Param("userId") Long userId, @Param("startDate") LocalDate startDate);
}
