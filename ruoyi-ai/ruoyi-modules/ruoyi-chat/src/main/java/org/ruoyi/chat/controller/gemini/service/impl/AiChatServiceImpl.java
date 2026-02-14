package org.ruoyi.chat.controller.gemini.service.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.chat.controller.chat.GeminiImageAnalyseController;
import org.ruoyi.chat.controller.gemini.service.AiChatService;
import org.ruoyi.chat.enums.AiSceneType;
import org.ruoyi.chat.service.chat.IAiRightService;
import org.ruoyi.chat.util.PromptLoaderService;
import org.ruoyi.common.core.exception.ServiceException;
import org.ruoyi.common.core.utils.DateUtils;
import org.ruoyi.common.satoken.utils.LoginHelper;
import org.ruoyi.domain.vo.SysPromptKeywordVo;
import org.ruoyi.service.ISysPromptKeywordService;
import org.ruoyi.system.domain.bo.TenantUserAiRightsBo;
import org.ruoyi.system.domain.vo.TenantUserAiRightsVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class AiChatServiceImpl implements AiChatService {

    /**
    * 使用 AI 专用的 RestTemplate
    * 通过 @Qualifier 指定 Bean 名称，避免与其他模块冲突
    */
    @Autowired
    @Qualifier("aiRestTemplate")
    private RestTemplate restTemplate;

    @Autowired
    private IAiRightService aiRightService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ai.ai302.baseUrl}")
    private String baseUrl;

    @Value("${ai.ai302.apikey}")
    private String apiKey;

    @Value("${ai.ai302.model}")
    private String model;

    @Autowired
    private PromptLoaderService loaderService;

    @Autowired
    private ISysPromptKeywordService sysPromptKeywordService;

    @Override
    public String optimizePrompt(String prompt, int industry) {
        log.info("========== 开始处理Prompt优化请求 ==========");
        log.info("用户输入的prompt长度: {}", prompt != null ? prompt.length() : 0);

        if (!StringUtils.hasText(prompt)) {
            throw new ServiceException("prompt 不能为空");
        }
        if (!StringUtils.hasText(apiKey)) {
            throw new ServiceException("AI302_API_KEY 未配置");
        }

        log.info("配置信息 - baseUrl: {}, model: {}, apiKey前缀: {}...",
                baseUrl, model, apiKey.substring(0, Math.min(10, apiKey.length())));

        // 权益校验
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            throw new ServiceException("当前用户不存在");
        }
        log.info("当前用户ID: {}", userId);

        TenantUserAiRightsBo rightsBo = new TenantUserAiRightsBo();
        rightsBo.setUserId(userId);
        TenantUserAiRightsVo rights = aiRightService.queryByUserId(rightsBo);
        log.info("用户权益信息: {}", rights);

        if (rights == null || rights.getImgRights() == null || rights.getImgRights() < 1) {
            throw new ServiceException("权益次数已使用完毕,请充值后重试");
        }

        // 1) 构建请求体
        ChatCompletionRequest requestBody = new ChatCompletionRequest();
        requestBody.setModel(model);

        List<Message> messages = new ArrayList<>();

        String systemPrompt = "";
        SysPromptKeywordVo sysPromptKeywordVo = sysPromptKeywordService.queryByCategory(String.valueOf(industry));
        if(queryDbConfigKeyword(sysPromptKeywordVo,industry)){
            // 获取配置的提示词内容
            systemPrompt = sysPromptKeywordVo.getGenerateKeywordContent();
            log.info("[优化提示词] 使用数据库配置的提示词：{}", systemPrompt);
        }else{
            // 使用精简后的系统提示词
            systemPrompt = loaderService.getGeneratePrompt(industry);
            log.info("[优化提示词] 使用代码配置的提示词：{}", systemPrompt);
        }
        messages.add(new Message("system", systemPrompt));
        messages.add(new Message("user", prompt));

        requestBody.setMessages(messages);
        requestBody.setTemperature(0.7);
        requestBody.setMaxTokens(8192);

        // 打印请求参数（精简版）
        log.info("========== 发送给AI的请求信息 ==========");
        log.info("请求URL: {}/v1/chat/completions", baseUrl);
        log.info("消息数量: {}", messages.size());
        log.info("系统提示词长度: {} 字符", systemPrompt.length());
        log.info("用户提示词长度: {} 字符", prompt.length());

        // 2) 设置请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.setBearerAuth(apiKey);

        HttpEntity<ChatCompletionRequest> entity = new HttpEntity<>(requestBody, headers);

        // 3) 调用 AI 接口
        ResponseEntity<ChatCompletionResponse> resp;
        try {
            log.info("开始调用AI接口...");
            long startTime = System.currentTimeMillis();

            resp = restTemplate.exchange(
                    baseUrl + "/v1/chat/completions",
                    HttpMethod.POST,
                    entity,
                    ChatCompletionResponse.class
            );

            long endTime = System.currentTimeMillis();
            log.info("AI接口调用成功, HTTP状态码: {}, 耗时: {}ms",
                    resp.getStatusCode(), (endTime - startTime));
        } catch (Exception e) {
            log.error("调用AI接口失败", e);
            throw new ServiceException("调用AI接口失败：" + e.getMessage());
        }

        // 4) 解析响应
        ChatCompletionResponse body = resp.getBody();

        if (resp.getStatusCode() != HttpStatus.OK || body == null ||
                body.getChoices() == null || body.getChoices().isEmpty()) {
            log.error("AI接口返回异常 - HTTP状态: {}, body为null: {}",
                    resp.getStatusCode(), body == null);
            throw new ServiceException("AI接口返回异常，HTTP=" + resp.getStatusCode());
        }

        Choice firstChoice = body.getChoices().get(0);
        RespMessage message = firstChoice != null ? firstChoice.getMessage() : null;

        if (message == null || !StringUtils.hasText(message.getContent())) {
            log.error("AI接口返回content为空");
            throw new ServiceException("AI接口返回content为空");
        }

        log.info("========== 成功获取AI返回内容 ==========");
        log.info("返回的content长度: {} 字符", message.getContent().length());

        // 5) 扣减权益
        try {
            log.info("开始扣减权益...");
            aiRightService.deductImageRights(userId, 1, AiSceneType.PROMPT_OPTIMIZE.getCode());
            log.info("DEDUCT_IMAGE_SUCCESS,deductCount:1;userId:{};type:{};currentTime:{}",
                    userId, AiSceneType.PROMPT_OPTIMIZE.getCode(), DateUtils.getTime());
        } catch (ServiceException e) {
            log.error("权益扣减失败: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("权益扣减异常", e);
            throw new ServiceException("权益扣减失败：" + e.getMessage());
        }

        log.info("========== Prompt优化请求处理完成 ==========");
        return message.getContent();
    }

    private boolean queryDbConfigKeyword(SysPromptKeywordVo sysPromptKeywordVo, int industry) {
        if (sysPromptKeywordVo == null) {
            log.error("analyzeImage sysPromptKeywordVo null,Industry:" + industry + "not config");
            return Boolean.FALSE;
        }
        String online = sysPromptKeywordVo.getOnline();
        if ("yes".equalsIgnoreCase(online)) {
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    // ===== DTO =====

    @Data
    public static class ChatCompletionRequest {
        private String model;
        private List<Message> messages;
        private double temperature;
        private int maxTokens;
    }

    @Data
    public static class Message {
        private String role;
        private String content;

        public Message() {}
        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ChatCompletionResponse {
        private List<Choice> choices;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Choice {
        private RespMessage message;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RespMessage {
        private String role;
        private String content;
    }
}