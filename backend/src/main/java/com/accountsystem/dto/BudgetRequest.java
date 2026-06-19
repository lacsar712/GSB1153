package com.accountsystem.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetRequest {

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @NotNull(message = "预算月份不能为空")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "预算月份格式应为YYYY-MM")
    private String budgetMonth;

    @NotNull(message = "预算金额不能为空")
    @DecimalMin(value = "0.01", message = "预算金额必须大于0")
    private BigDecimal amountUsd;
}
