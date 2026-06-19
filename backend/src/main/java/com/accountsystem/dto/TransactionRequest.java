package com.accountsystem.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class TransactionRequest {
    @NotNull(message = "账户ID不能为空")
    private Long accountId;
    
    @NotNull(message = "交易类型不能为空")
    private Integer type; // 1-收入, 2-支出
    
    @NotNull(message = "金额不能为空")
    @Positive(message = "金额必须大于0")
    private BigDecimal amount;
    
    private String currency = "CNY";
    
    private String description;
    
    private String category;
    
    @NotNull(message = "交易日期不能为空")
    private LocalDate transactionDate;
}
