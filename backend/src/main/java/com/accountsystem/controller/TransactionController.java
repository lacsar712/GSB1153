package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.dto.TransactionRequest;
import com.accountsystem.entity.Transaction;
import com.accountsystem.entity.User;
import com.accountsystem.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    
    private final TransactionService transactionService;
    
    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }
    
    @GetMapping
    public Result<List<Transaction>> getTransactions(@AuthenticationPrincipal User currentUser,
                                                     @RequestParam(required = false) Long accountId) {
        List<Transaction> transactions;
        if (accountId != null) {
            transactions = transactionService.getTransactionsByAccount(accountId);
        } else {
            transactions = transactionService.getTransactions(currentUser.getId());
        }
        return Result.success(transactions);
    }
    
    @GetMapping("/{id}")
    public Result<Transaction> getTransaction(@PathVariable Long id) {
        Transaction transaction = transactionService.getTransaction(id);
        return Result.success(transaction);
    }
    
    @PostMapping
    public Result<Transaction> createTransaction(@AuthenticationPrincipal User currentUser,
                                                 @Valid @RequestBody TransactionRequest request) {
        Transaction transaction = transactionService.createTransaction(currentUser.getId(), request);
        return Result.success("交易记录创建成功", transaction);
    }
    
    @PutMapping("/{id}")
    public Result<Transaction> updateTransaction(@PathVariable Long id,
                                                 @AuthenticationPrincipal User currentUser,
                                                 @Valid @RequestBody TransactionRequest request) {
        Transaction transaction = transactionService.updateTransaction(id, currentUser.getId(), request);
        return Result.success("交易记录更新成功", transaction);
    }
    
    @DeleteMapping("/{id}")
    public Result<Void> deleteTransaction(@PathVariable Long id,
                                          @AuthenticationPrincipal User currentUser) {
        transactionService.deleteTransaction(id, currentUser.getId());
        return Result.success("交易记录删除成功", null);
    }
}
