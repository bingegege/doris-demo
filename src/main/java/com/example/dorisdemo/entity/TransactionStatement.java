package com.example.dorisdemo.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author zhenghuan
 * @date 2026/04/19
 */
@Data
public class TransactionStatement {
    private Long id;
    private Long projectId;
    private Long customerId;
    private LocalDateTime transactionTime;
    private BigDecimal amount;
    private String merchant;
    private String category;
    private List<Integer> hitTagIds;  // 标签ID数组
    private LocalDate dt;  // 分区字段
}
