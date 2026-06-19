package com.accountsystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("transactions")
public class Transaction {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long accountId;
    
    private Long userId;
    
    private Integer type; // 1-收入, 2-支出
    
    private BigDecimal amount;
    
    private BigDecimal amountUsd;
    
    private BigDecimal exchangeRate;
    
    private String currency;
    
    private String description;
    
    private String category;
    
    private LocalDate transactionDate;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    // 非数据库字段
    @TableField(exist = false)
    private String accountName;
    
    @TableField(exist = false)
    private String accountCurrency;
}
