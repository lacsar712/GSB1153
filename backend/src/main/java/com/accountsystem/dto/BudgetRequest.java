package com.accountsystem.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class BudgetRequest {
    @NotBlank(message = "交易分类不能为空")
    private String category;
    
    @NotNull(message = "预算上限不能为空")
    @DecimalMin(value = "0.01", message = "预算上限必须大于0")
    private BigDecimal budgetLimit;
    
    @NotNull(message = "年份不能为空")
    private Integer budgetYear;
    
    @NotNull(message = "月份不能为空")
    private Integer budgetMonth;
}
