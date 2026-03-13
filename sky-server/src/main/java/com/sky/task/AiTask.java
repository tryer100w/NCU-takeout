package com.sky.task;

import com.sky.service.ai.DishEmbeddingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * AI 相关定时任务
 */
@Slf4j
@Component
public class AiTask {

    @Autowired
    private DishEmbeddingService dishEmbeddingService;

    /**
     * 每日 0 点更新菜品向量数据
     * cron 表达式：秒 分 时 日 月 周
     * 每天凌晨 2 点执行（避免午夜高峰）
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void updateDishEmbeddings() {
        log.info("定时任务开始：更新菜品向量数据");
        
        try {
            dishEmbeddingService.updateAllDishEmbeddings();
            log.info("定时任务完成：菜品向量数据已更新");
        } catch (Exception e) {
            log.error("定时任务失败：更新菜品向量数据异常", e);
        }
    }
}
