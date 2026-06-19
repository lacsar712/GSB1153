package com.accountsystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("budgets")
public class Budget {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long categoryId;

    private String budgetMonth;

    private BigDecimal amountUsd;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String categoryName;

    @TableField(exist = false)
    private String categoryIcon;

    @TableField(exist = false)
    private String categoryColor;

    @TableField(exist = false)
    private BigDecimal usedAmount;

    @TableField(exist = false)
    private BigDecimal remainingAmount;

    @TableField(exist = false)
    private BigDecimal usageRate;

    @TableField(exist = false)
    private String status;
}
