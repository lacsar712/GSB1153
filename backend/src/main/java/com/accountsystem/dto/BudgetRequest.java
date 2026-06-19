package com.accountsystem.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class BudgetRequest {
    @NotNull(message = "分类ID不能为空")
    private Long categoryId;

    @NotBlank(message = "预算月份不能为空")
    private String budgetMonth;

    @NotNull(message = "预算上限不能为空")
    @DecimalMin(value = "0.01", message = "预算上限必须大于0")
    private BigDecimal budgetLimit;
}
