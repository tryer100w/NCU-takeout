package com.sky.config;

import com.sky.properties.AliOssProperties;
import com.sky.utils.AliOssUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;



/**
 * @Description: 创建aliossUtil对象$
 * @Author: xrh
 * @Date: $
 */
@Configuration
@Slf4j
public class OssConfiguration {
    @Bean
    @ConditionalOnBean
    public AliOssUtil AliOssUtil (AliOssProperties aliOssProperties){
        log.info("创建阿里云文件上传工具类，对象：{}",aliOssProperties);
        return new AliOssUtil(aliOssProperties.getEndpoint(),
                aliOssProperties.getAccessKeyId(),
                aliOssProperties.getAccessKeySecret(),
                aliOssProperties.getBucketName());

    }
}
