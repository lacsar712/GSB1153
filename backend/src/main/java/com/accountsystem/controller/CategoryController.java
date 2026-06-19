package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.dto.CategoryRequest;
import com.accountsystem.entity.AccountCategory;
import com.accountsystem.entity.User;
import com.accountsystem.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    
    private final CategoryService categoryService;
    
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }
    
    @GetMapping
    public Result<List<AccountCategory>> getCategories(@AuthenticationPrincipal User currentUser) {
        List<AccountCategory> categories = categoryService.getCategories(currentUser.getId());
        return Result.success(categories);
    }
    
    @GetMapping("/{id}")
    public Result<AccountCategory> getCategory(@PathVariable Long id) {
        AccountCategory category = categoryService.getCategory(id);
        return Result.success(category);
    }
    
    @PostMapping
    public Result<AccountCategory> createCategory(@AuthenticationPrincipal User currentUser,
                                                  @Valid @RequestBody CategoryRequest request) {
        AccountCategory category = categoryService.createCategory(currentUser.getId(), request);
        return Result.success("分类创建成功", category);
    }
    
    @PutMapping("/{id}")
    public Result<AccountCategory> updateCategory(@PathVariable Long id,
                                                  @AuthenticationPrincipal User currentUser,
                                                  @Valid @RequestBody CategoryRequest request) {
        AccountCategory category = categoryService.updateCategory(id, currentUser.getId(), request);
        return Result.success("分类更新成功", category);
    }
    
    @DeleteMapping("/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id,
                                       @AuthenticationPrincipal User currentUser) {
        categoryService.deleteCategory(id, currentUser.getId());
        return Result.success("分类删除成功", null);
    }
}
