package com.sky.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 自动下单结果 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutoOrderResultVO {
    private Boolean success;
    private String message;
    private Long orderId;
    private BigDecimal amount;
}
