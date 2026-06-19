package com.accountsystem.service;

import com.accountsystem.dto.TransactionRequest;
import com.accountsystem.entity.Account;
import com.accountsystem.entity.Transaction;
import com.accountsystem.exception.BusinessException;
import com.accountsystem.mapper.AccountMapper;
import com.accountsystem.mapper.TransactionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TransactionService {
    
    private final TransactionMapper transactionMapper;
    private final AccountMapper accountMapper;
    private final AccountService accountService;
    private final ExchangeRateService exchangeRateService;
    
    public TransactionService(TransactionMapper transactionMapper, 
                              AccountMapper accountMapper,
                              AccountService accountService,
                              ExchangeRateService exchangeRateService) {
        this.transactionMapper = transactionMapper;
        this.accountMapper = accountMapper;
        this.accountService = accountService;
        this.exchangeRateService = exchangeRateService;
    }
    
    public List<Transaction> getTransactions(Long userId) {
        return transactionMapper.findByUserIdWithAccount(userId);
    }
    
    public List<Transaction> getTransactionsByAccount(Long accountId) {
        return transactionMapper.findByAccountIdWithDetails(accountId);
    }
    
    public Transaction getTransaction(Long id) {
        return transactionMapper.selectById(id);
    }
    
    @Transactional
    public Transaction createTransaction(Long userId, TransactionRequest request) {
        // 验证账户
        Account account = accountMapper.selectById(request.getAccountId());
        if (account == null || !account.getUserId().equals(userId)) {
            throw new BusinessException("账户不存在");
        }
        
        Transaction transaction = new Transaction();
        transaction.setAccountId(request.getAccountId());
        transaction.setUserId(userId);
        transaction.setType(request.getType());
        transaction.setAmount(request.getAmount());
        transaction.setCurrency(request.getCurrency() != null ? request.getCurrency() : account.getCurrency());
        transaction.setDescription(request.getDescription());
        transaction.setCategory(request.getCategory());
        transaction.setTransactionDate(request.getTransactionDate());
        
        // 收入时换算美元金额
        if (request.getType() == 1) {
            String currency = transaction.getCurrency();
            ExchangeRateService.ConversionResult result = 
                exchangeRateService.convertToUsd(request.getAmount(), currency);
            transaction.setAmountUsd(result.getAmount());
            transaction.setExchangeRate(result.getRate());
        }
        
        transactionMapper.insert(transaction);
        
        // 更新账户余额
        accountService.updateBalance(request.getAccountId(), request.getAmount(), request.getType());
        
        return transaction;
    }
    
    @Transactional
    public Transaction updateTransaction(Long id, Long userId, TransactionRequest request) {
        Transaction transaction = transactionMapper.selectById(id);
        if (transaction == null || !transaction.getUserId().equals(userId)) {
            throw new BusinessException("交易记录不存在");
        }
        
        // 验证账户
        Account account = accountMapper.selectById(request.getAccountId());
        if (account == null || !account.getUserId().equals(userId)) {
            throw new BusinessException("账户不存在");
        }
        
        // 先回滚原来的余额变动
        accountService.updateBalance(transaction.getAccountId(), transaction.getAmount(), 
            transaction.getType() == 1 ? 2 : 1); // 反向操作
        
        // 更新交易信息
        transaction.setAccountId(request.getAccountId());
        transaction.setType(request.getType());
        transaction.setAmount(request.getAmount());
        transaction.setCurrency(request.getCurrency() != null ? request.getCurrency() : account.getCurrency());
        transaction.setDescription(request.getDescription());
        transaction.setCategory(request.getCategory());
        transaction.setTransactionDate(request.getTransactionDate());
        
        // 收入时重新换算美元金额
        if (request.getType() == 1) {
            String currency = transaction.getCurrency();
            ExchangeRateService.ConversionResult result = 
                exchangeRateService.convertToUsd(request.getAmount(), currency);
            transaction.setAmountUsd(result.getAmount());
            transaction.setExchangeRate(result.getRate());
        } else {
            transaction.setAmountUsd(null);
            transaction.setExchangeRate(null);
        }
        
        transactionMapper.updateById(transaction);
        
        // 应用新的余额变动
        accountService.updateBalance(request.getAccountId(), request.getAmount(), request.getType());
        
        return transaction;
    }
    
    @Transactional
    public void deleteTransaction(Long id, Long userId) {
        Transaction transaction = transactionMapper.selectById(id);
        if (transaction == null || !transaction.getUserId().equals(userId)) {
            throw new BusinessException("交易记录不存在");
        }
        
        // 回滚余额变动
        accountService.updateBalance(transaction.getAccountId(), transaction.getAmount(),
            transaction.getType() == 1 ? 2 : 1); // 反向操作
        
        transactionMapper.deleteById(id);
    }
}
