package org.ruoyi.chat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * AI 模块专用 RestTemplate 配置
 * 使用独立的 Bean 名称避免与其他模块冲突
 */
@Configuration
public class RestTemplateConfig {

    /**
     * AI 专用 RestTemplate
     * 配置更长的超时时间以适应 AI 接口特性：
     * - AI 模型推理需要较长时间
     * - 网络传输大量数据（提示词 + 响应内容）
     */
    @Bean("aiRestTemplate")
    public RestTemplate aiRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();

        // 连接超时：30秒
        // 用于建立 TCP 连接的最大等待时间
        factory.setConnectTimeout(30000);

        // 读取超时：120秒（2分钟）
        // 用于等待 AI 服务返回响应的最大时间
        // 建议范围：60-180秒，根据实际业务调整
        factory.setReadTimeout(120000);

        return new RestTemplate(factory);
    }
}