package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.dto.AccountRequest;
import com.accountsystem.entity.Account;
import com.accountsystem.entity.User;
import com.accountsystem.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    
    private final AccountService accountService;
    
    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }
    
    @GetMapping
    public Result<List<Account>> getAccounts(@AuthenticationPrincipal User currentUser) {
        List<Account> accounts = accountService.getAccounts(currentUser.getId());
        return Result.success(accounts);
    }
    
    @GetMapping("/{id}")
    public Result<Account> getAccount(@PathVariable Long id) {
        Account account = accountService.getAccount(id);
        return Result.success(account);
    }
    
    @PostMapping
    public Result<Account> createAccount(@AuthenticationPrincipal User currentUser,
                                         @Valid @RequestBody AccountRequest request) {
        Account account = accountService.createAccount(currentUser.getId(), request);
        return Result.success("账户创建成功", account);
    }
    
    @PutMapping("/{id}")
    public Result<Account> updateAccount(@PathVariable Long id,
                                         @AuthenticationPrincipal User currentUser,
                                         @Valid @RequestBody AccountRequest request) {
        Account account = accountService.updateAccount(id, currentUser.getId(), request);
        return Result.success("账户更新成功", account);
    }
    
    @DeleteMapping("/{id}")
    public Result<Void> deleteAccount(@PathVariable Long id,
                                      @AuthenticationPrincipal User currentUser) {
        accountService.deleteAccount(id, currentUser.getId());
        return Result.success("账户删除成功", null);
    }
}
