package com.sky.service.ai;

import com.sky.vo.AutoOrderResultVO;
import com.sky.vo.DishRecommendationVO;

import java.util.List;

/**
 * 智能客服服务接口
 */
public interface AiCustomerService {
    
    /**
     * 聊天并推荐菜品
     * @param userId 用户 ID
     * @param message 用户消息
     * @return AI 回复
     */
    String chat(Long userId, String message);
    
    /**
     * 根据对话自动下单
     * @param userId 用户 ID
     * @param message 用户消息（包含要点的菜品信息）
     * @return 下单结果
     */
    AutoOrderResultVO autoOrder(Long userId, String message);
    
    /**
     * 获取个性化推荐菜品（基于历史订单和向量相似度）
     * @param userId 用户 ID
     * @param limit 返回数量限制
     * @return 推荐菜品列表
     */
    List<DishRecommendationVO> getRecommendations(Long userId, int limit);
    
    /**
     * 语义搜索菜品
     * @param query 查询文本
     * @param limit 返回数量限制
     * @return 搜索结果
     */
    List<DishRecommendationVO> searchDishes(String query, int limit);
}
