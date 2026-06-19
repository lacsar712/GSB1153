package com.accountsystem.service;

import com.accountsystem.dto.AccountRequest;
import com.accountsystem.entity.Account;
import com.accountsystem.exception.BusinessException;
import com.accountsystem.mapper.AccountMapper;
import com.accountsystem.mapper.TransactionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AccountService {
    
    private final AccountMapper accountMapper;
    private final TransactionMapper transactionMapper;
    
    public AccountService(AccountMapper accountMapper, TransactionMapper transactionMapper) {
        this.accountMapper = accountMapper;
        this.transactionMapper = transactionMapper;
    }
    
    public List<Account> getAccounts(Long userId) {
        return accountMapper.findByUserIdWithCategory(userId);
    }
    
    public Account getAccount(Long id) {
        return accountMapper.findByIdWithCategory(id);
    }
    
    @Transactional
    public Account createAccount(Long userId, AccountRequest request) {
        Account account = new Account();
        account.setUserId(userId);
        account.setName(request.getName());
        account.setCategoryId(request.getCategoryId());
        account.setCurrency(request.getCurrency());
        account.setBalance(request.getBalance());
        account.setDescription(request.getDescription());
        account.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        
        accountMapper.insert(account);
        return accountMapper.findByIdWithCategory(account.getId());
    }
    
    @Transactional
    public Account updateAccount(Long id, Long userId, AccountRequest request) {
        Account account = accountMapper.selectById(id);
        if (account == null || !account.getUserId().equals(userId)) {
            throw new BusinessException("账户不存在");
        }
        
        account.setName(request.getName());
        account.setCategoryId(request.getCategoryId());
        account.setCurrency(request.getCurrency());
        account.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            account.setStatus(request.getStatus());
        }
        // 余额通过交易自动更新，这里只允许初始化时设置
        
        accountMapper.updateById(account);
        return accountMapper.findByIdWithCategory(id);
    }
    
    @Transactional
    public void deleteAccount(Long id, Long userId) {
        Account account = accountMapper.selectById(id);
        if (account == null || !account.getUserId().equals(userId)) {
            throw new BusinessException("账户不存在");
        }
        
        // 检查是否有交易记录
        Long transactionCount = transactionMapper.selectCount(
            new LambdaQueryWrapper<com.accountsystem.entity.Transaction>()
                .eq(com.accountsystem.entity.Transaction::getAccountId, id)
        );
        if (transactionCount > 0) {
            throw new BusinessException("该账户有 " + transactionCount + " 条交易记录，无法删除");
        }
        
        accountMapper.deleteById(id);
    }
    
    @Transactional
    public void updateBalance(Long accountId, java.math.BigDecimal amount, Integer type) {
        Account account = accountMapper.selectById(accountId);
        if (account != null) {
            if (type == 1) { // 收入
                account.setBalance(account.getBalance().add(amount));
            } else { // 支出
                account.setBalance(account.getBalance().subtract(amount));
            }
            accountMapper.updateById(account);
        }
    }
}
