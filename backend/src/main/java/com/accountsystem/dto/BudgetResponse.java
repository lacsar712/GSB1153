package com.accountsystem.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class BudgetResponse {
    private Long id;

    private Long userId;

    private Long categoryId;

    private String categoryName;

    private String categoryIcon;

    private String categoryColor;

    private String budgetMonth;

    private BigDecimal amount;

    private BigDecimal usedAmount;

    private BigDecimal remainingAmount;

    private BigDecimal usageRate;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
