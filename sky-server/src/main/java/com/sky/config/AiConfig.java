package com.sky.config;

import dev.langchain4j.model.dashscope.QwenChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 配置类
 */
@Configuration
public class AiConfig {

    @Value("${sky.ai.api-key}")
    private String apiKey;

    @Value("${sky.ai.model}")
    private String modelName;

    /**
     * 配置 Qwen 聊天模型
     */
    @Bean
    public QwenChatModel chatModel() {
        return QwenChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(0.7f)
                .maxTokens(1024)
                .build();
    }
}
