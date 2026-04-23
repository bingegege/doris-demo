package com.example.dorisdemo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * RestTemplate 配置
 * 优化 Stream Load HTTP 请求性能
 */
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        ClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        
        // 设置连接超时时间(毫秒)
        ((SimpleClientHttpRequestFactory) factory).setConnectTimeout(30000);
        
        // 设置读取超时时间(毫秒) - Stream Load 可能需要较长时间
        ((SimpleClientHttpRequestFactory) factory).setReadTimeout(600000);
        
        return new RestTemplate(factory);
    }
}
