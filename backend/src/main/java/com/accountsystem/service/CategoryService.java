package com.accountsystem.service;

import com.accountsystem.dto.CategoryRequest;
import com.accountsystem.entity.AccountCategory;
import com.accountsystem.exception.BusinessException;
import com.accountsystem.mapper.AccountCategoryMapper;
import com.accountsystem.mapper.AccountMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {
    
    private final AccountCategoryMapper categoryMapper;
    private final AccountMapper accountMapper;
    
    public CategoryService(AccountCategoryMapper categoryMapper, AccountMapper accountMapper) {
        this.categoryMapper = categoryMapper;
        this.accountMapper = accountMapper;
    }
    
    public List<AccountCategory> getCategories(Long userId) {
        return categoryMapper.selectList(
            new LambdaQueryWrapper<AccountCategory>()
                .eq(AccountCategory::getUserId, userId)
                .orderByAsc(AccountCategory::getSortOrder)
                .orderByDesc(AccountCategory::getCreatedAt)
        );
    }
    
    public AccountCategory getCategory(Long id) {
        return categoryMapper.selectById(id);
    }
    
    @Transactional
    public AccountCategory createCategory(Long userId, CategoryRequest request) {
        // 检查同名分类
        Long count = categoryMapper.selectCount(
            new LambdaQueryWrapper<AccountCategory>()
                .eq(AccountCategory::getUserId, userId)
                .eq(AccountCategory::getName, request.getName())
        );
        if (count > 0) {
            throw new BusinessException("分类名称已存在");
        }
        
        AccountCategory category = new AccountCategory();
        category.setUserId(userId);
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());
        category.setDescription(request.getDescription());
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        
        categoryMapper.insert(category);
        return category;
    }
    
    @Transactional
    public AccountCategory updateCategory(Long id, Long userId, CategoryRequest request) {
        AccountCategory category = categoryMapper.selectById(id);
        if (category == null || !category.getUserId().equals(userId)) {
            throw new BusinessException("分类不存在");
        }
        
        // 检查同名分类（排除自身）
        Long count = categoryMapper.selectCount(
            new LambdaQueryWrapper<AccountCategory>()
                .eq(AccountCategory::getUserId, userId)
                .eq(AccountCategory::getName, request.getName())
                .ne(AccountCategory::getId, id)
        );
        if (count > 0) {
            throw new BusinessException("分类名称已存在");
        }
        
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());
        category.setDescription(request.getDescription());
        if (request.getSortOrder() != null) {
            category.setSortOrder(request.getSortOrder());
        }
        
        categoryMapper.updateById(category);
        return category;
    }
    
    @Transactional
    public void deleteCategory(Long id, Long userId) {
        AccountCategory category = categoryMapper.selectById(id);
        if (category == null || !category.getUserId().equals(userId)) {
            throw new BusinessException("分类不存在");
        }
        
        // 检查是否有关联账户
        Long accountCount = accountMapper.selectCount(
            new LambdaQueryWrapper<com.accountsystem.entity.Account>()
                .eq(com.accountsystem.entity.Account::getCategoryId, id)
        );
        if (accountCount > 0) {
            throw new BusinessException("该分类下有 " + accountCount + " 个账户，无法删除");
        }
        
        categoryMapper.deleteById(id);
    }
}
