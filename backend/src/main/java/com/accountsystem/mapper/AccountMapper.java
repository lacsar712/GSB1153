package com.accountsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.accountsystem.entity.Account;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface AccountMapper extends BaseMapper<Account> {
    
    @Select("SELECT a.*, c.name as category_name, c.color as category_color, c.icon as category_icon " +
            "FROM accounts a LEFT JOIN account_categories c ON a.category_id = c.id " +
            "WHERE a.user_id = #{userId} ORDER BY a.created_at DESC")
    List<Account> findByUserIdWithCategory(Long userId);
    
    @Select("SELECT a.*, c.name as category_name, c.color as category_color, c.icon as category_icon " +
            "FROM accounts a LEFT JOIN account_categories c ON a.category_id = c.id " +
            "WHERE a.id = #{id}")
    Account findByIdWithCategory(Long id);
}
