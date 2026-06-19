package com.accountsystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class AccountRequest {
    @NotBlank(message = "账户名称不能为空")
    private String name;
    
    private Long categoryId;
    
    private String currency = "CNY";
    
    private BigDecimal balance = BigDecimal.ZERO;
    
    private String description;
    
    private Integer status = 1;
}
