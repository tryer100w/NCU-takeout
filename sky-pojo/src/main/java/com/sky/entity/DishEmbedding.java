package com.sky.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 菜品向量实体类
 * 用于存储菜品的向量表示，支持语义搜索和推荐
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DishEmbedding implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    // 菜品 ID
    private Long dishId;

    // 菜品名称
    private String dishName;

    // 菜品描述文本（用于生成向量）
    private String descriptionText;

    // 向量数据（JSON 格式存储）
    private String embeddingVector;

    // 分类 ID
    private Long categoryId;

    // 价格
    private java.math.BigDecimal price;

    // 状态 0 停售 1 起售
    private Integer status;

    // 创建时间
    private LocalDateTime createTime;

    // 更新时间
    private LocalDateTime updateTime;
}
