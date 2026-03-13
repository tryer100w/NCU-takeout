package com.sky.service.ai;

import dev.langchain4j.data.embedding.Embedding;

import java.util.List;

/**
 * 菜品向量化服务接口
 */
public interface DishEmbeddingService {
    
    /**
     * 生成菜品的向量表示
     * @param text 文本描述
     * @return 向量数据
     */
    float[] generateEmbedding(String text);
    
    /**
     * 更新所有在售菜品的向量数据（每日 0 点执行）
     */
    void updateAllDishEmbeddings();
    
    /**
     * 根据语义搜索相似菜品
     * @param query 查询文本
     * @param limit 返回数量限制
     * @return 相似的菜品 ID 列表
     */
    List<Long> searchSimilarDishes(String query, int limit);
    
    /**
     * 计算两个向量的相似度（余弦相似度）
     * @param vector1 向量 1
     * @param vector2 向量 2
     * @return 相似度 (0-1)
     */
    double cosineSimilarity(float[] vector1, float[] vector2);
}
