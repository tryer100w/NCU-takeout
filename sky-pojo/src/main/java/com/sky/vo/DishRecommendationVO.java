package com.sky.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 菜品推荐信息 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DishRecommendationVO {
    private Long id;
    private String name;
    private BigDecimal price;
    private String description;
    private String reason;
    private Double similarity; // 相似度得分
}
