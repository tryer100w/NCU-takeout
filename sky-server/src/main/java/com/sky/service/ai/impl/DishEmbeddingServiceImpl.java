package com.sky.service.ai.impl;

import com.alibaba.fastjson.JSON;
import com.sky.entity.Dish;
import com.sky.entity.DishEmbedding;
import com.sky.mapper.DishEmbeddingMapper;
import com.sky.mapper.DishMapper;
import com.sky.service.ai.DishEmbeddingService;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.dashscope.QwenEmbeddingModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 菜品向量化服务实现类
 */
@Slf4j
@Service
public class DishEmbeddingServiceImpl implements DishEmbeddingService {

    @Value("${sky.ai.api-key}")
    private String apiKey;

    @Autowired
    private DishMapper dishMapper;

    @Autowired
    private DishEmbeddingMapper dishEmbeddingMapper;

    @Override
    public float[] generateEmbedding(String text) {
        try {
            log.info("生成文本向量：{}", text);
            
            // 使用 Qwen 的 embedding 模型
            QwenEmbeddingModel embeddingModel = QwenEmbeddingModel.builder()
                    .apiKey(apiKey)
                    .modelName("text-embedding-v2")
                    .build();
            
            Embedding embedding = embeddingModel.embed(text).content();
            return embedding.vector();
        } catch (Exception e) {
            log.error("生成向量失败", e);
            throw new RuntimeException("生成向量失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAllDishEmbeddings() {
        log.info("开始更新所有菜品向量数据...");
        
        try {
            // 1. 查询所有在售菜品
            Dish dishQuery = Dish.builder().status(1).build();
            List<Dish> dishes = dishMapper.list(dishQuery);
            log.info("共查询到 {} 个在售菜品", dishes.size());
            
            if (dishes.isEmpty()) {
                log.warn("没有在售菜品，跳过更新");
                return;
            }
            
            // 2. 清空旧的向量数据
            dishEmbeddingMapper.deleteAll();
            log.info("已清空旧的向量数据");
            
            // 3. 为每个菜品生成向量并保存
            List<DishEmbedding> embeddings = new ArrayList<>();
            for (Dish dish : dishes) {
                try {
                    // 构建描述文本（包含名称、分类、描述等信息）
                    String descriptionText = buildDescriptionText(dish);
                    
                    // 生成向量
                    float[] vector = generateEmbedding(descriptionText);
                    
                    // 创建实体
                    DishEmbedding embedding = DishEmbedding.builder()
                            .dishId(dish.getId())
                            .dishName(dish.getName())
                            .descriptionText(descriptionText)
                            .embeddingVector(JSON.toJSONString(vector))
                            .categoryId(dish.getCategoryId())
                            .price(dish.getPrice())
                            .status(dish.getStatus())
                            .createTime(LocalDateTime.now())
                            .updateTime(LocalDateTime.now())
                            .build();
                    
                    embeddings.add(embedding);
                    log.debug("已生成菜品 {} 的向量", dish.getName());
                    
                } catch (Exception e) {
                    log.error("生成菜品 {} 的向量失败", dish.getName(), e);
                }
            }
            
            // 4. 批量插入数据库
            if (!embeddings.isEmpty()) {
                dishEmbeddingMapper.batchInsert(embeddings);
                log.info("成功插入 {} 条菜品向量记录", embeddings.size());
            }
            
            log.info("菜品向量数据更新完成");
            
        } catch (Exception e) {
            log.error("更新菜品向量数据失败", e);
            throw new RuntimeException("更新菜品向量数据失败：" + e.getMessage());
        }
    }

    @Override
    public List<Long> searchSimilarDishes(String query, int limit) {
        try {
            log.info("搜索相似菜品，查询：{}, 限制：{}", query, limit);
            
            // 1. 生成查询向量
            float[] queryVector = generateEmbedding(query);
            
            // 2. 查询所有向量
            List<DishEmbedding> allEmbeddings = dishEmbeddingMapper.selectAll();
            
            if (allEmbeddings.isEmpty()) {
                log.warn("数据库中没有向量数据");
                return new ArrayList<>();
            }
            
            // 3. 计算相似度并排序
            List<DishSimilarity> similarities = new ArrayList<>();
            for (DishEmbedding embedding : allEmbeddings) {
                float[] dishVector = JSON.parseObject(embedding.getEmbeddingVector(), float[].class);
                double similarity = cosineSimilarity(queryVector, dishVector);
                
                similarities.add(new DishSimilarity(
                        embedding.getDishId(),
                        embedding.getDishName(),
                        similarity
                ));
            }
            
            // 4. 按相似度降序排序
            similarities.sort((a, b) -> Double.compare(b.similarity, a.similarity));
            
            // 5. 返回前 N 个结果
            List<Long> result = new ArrayList<>();
            for (int i = 0; i < Math.min(limit, similarities.size()); i++) {
                result.add(similarities.get(i).dishId);
            }
            
            log.info("找到 {} 个相似菜品", result.size());
            return result;
            
        } catch (Exception e) {
            log.error("搜索相似菜品失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public double cosineSimilarity(float[] vector1, float[] vector2) {
        if (vector1.length != vector2.length) {
            throw new IllegalArgumentException("向量维度不一致");
        }
        
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        
        for (int i = 0; i < vector1.length; i++) {
            dotProduct += vector1[i] * vector2[i];
            norm1 += Math.pow(vector1[i], 2);
            norm2 += Math.pow(vector2[i], 2);
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * 构建菜品的描述文本
     */
    private String buildDescriptionText(Dish dish) {
        StringBuilder sb = new StringBuilder();
        sb.append(dish.getName());
        
        if (dish.getDescription() != null && !dish.getDescription().isEmpty()) {
            sb.append(" - ").append(dish.getDescription());
        }
        
        // 可以添加分类信息等更多上下文
        return sb.toString();
    }

    /**
     * 内部类：菜品相似度
     */
    private static class DishSimilarity {
        Long dishId;
        String dishName;
        double similarity;

        public DishSimilarity(Long dishId, String dishName, double similarity) {
            this.dishId = dishId;
            this.dishName = dishName;
            this.similarity = similarity;
        }
    }
}
