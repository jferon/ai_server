package org.ruoyi.chat.service.chat.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.chat.enums.AiSceneType;
import org.ruoyi.chat.enums.ChatModeType;
import org.ruoyi.chat.service.chat.IAiRightService;
import org.ruoyi.chat.service.chat.IChatService;
import org.ruoyi.chat.support.ChatServiceHelper;
import org.ruoyi.common.chat.entity.chat.Message;
import org.ruoyi.common.chat.request.ChatRequest;
import org.ruoyi.common.core.utils.DateUtils;
import org.ruoyi.common.core.utils.StringUtils;
import org.ruoyi.domain.vo.ChatModelVo;
import org.ruoyi.domain.vo.PromptTemplateVo;
import org.ruoyi.service.IChatModelService;
import org.ruoyi.service.IPromptTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ChatGPT 5.2 模型实现
 * 使用 302.ai 的 responses API
 *
 * @author ageerle@163.com
 */
@Service
@Slf4j
public class ChatGPT52ChatImpl implements IChatService {

    @Autowired
    private IChatModelService chatModelService;

    @Autowired
    private IAiRightService aiRightService;

    @Autowired
    private IPromptTemplateService promptTemplateService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    // 重试配置
    private static final int MAX_RETRY_ATTEMPTS = 2;  // 最多重试2次
    private static final long RETRY_DELAY_MS = 1000;   // 重试间隔1秒

    @Override
    public SseEmitter chat(ChatRequest chatRequest, SseEmitter emitter) {
        // 获取模型配置
        ChatModelVo chatModelVo = chatModelService.selectModelByName(chatRequest.getModel());
        if (chatModelVo == null) {
            ChatServiceHelper.onStreamError(emitter, "模型配置不存在: " + chatRequest.getModel());
            return emitter;
        }

        // 异步处理流式响应
        executorService.execute(() -> {
            streamChatResponseWithRetry(chatRequest, emitter, chatModelVo);
        });

        return emitter;
    }

    /**
     * 带重试的流式聊天响应
     */
    private void streamChatResponseWithRetry(ChatRequest chatRequest, SseEmitter emitter, ChatModelVo chatModelVo) {
        int attempt = 0;
        Exception lastException = null;

        while (attempt <= MAX_RETRY_ATTEMPTS) {
            try {
                if (attempt > 0) {
                    log.info("ChatGPT 5.2 第 {} 次重试", attempt);
                    Thread.sleep(RETRY_DELAY_MS * attempt); // 指数退避
                }

                streamChatResponse(chatRequest, emitter, chatModelVo);
                return; // 成功则返回

            } catch (SocketTimeoutException e) {
                lastException = e;
                attempt++;
                if (attempt <= MAX_RETRY_ATTEMPTS) {
                    log.warn("ChatGPT 5.2 请求超时,准备第 {} 次重试", attempt);
                } else {
                    log.error("ChatGPT 5.2 请求超时,已达最大重试次数", e);
                }
            } catch (Exception e) {
                // 其他异常不重试,直接返回
                log.error("ChatGPT 5.2 请求失败: {}", e.getMessage(), e);
                ChatServiceHelper.onStreamError(emitter, e.getMessage());
                return;
            }
        }

        // 重试全部失败
        String errorMsg = String.format("ChatGPT 5.2 请求失败,已重试 %d 次仍然超时,建议稍后再试", MAX_RETRY_ATTEMPTS);
        log.error(errorMsg, lastException);
        ChatServiceHelper.onStreamError(emitter, errorMsg);
    }

    /**
     * 处理流式聊天响应
     */
    private void streamChatResponse(ChatRequest chatRequest, SseEmitter emitter, ChatModelVo chatModelVo) throws Exception {
        HttpURLConnection connection = null;
        BufferedReader reader = null;

        try {
            // 创建连接
            URL url = new URL(chatModelVo.getApiHost());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + chatModelVo.getApiKey());
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);
            connection.setDoInput(true);
            // 增加超时时间
            connection.setConnectTimeout(60000);  // 60秒
            connection.setReadTimeout(180000);    // 180秒

            // 构建请求体
            String requestBody = buildRequestBody(chatRequest, chatModelVo.getModelName());
            log.debug("ChatGPT 5.2 请求体: {}", requestBody);
            log.info("ChatGPT 5.2 开始发送请求,请求体大小: {} bytes",
                    requestBody.getBytes(StandardCharsets.UTF_8).length);

            // 发送请求
            long requestStartTime = System.currentTimeMillis();
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
                os.flush();
            }
            log.info("ChatGPT 5.2 请求发送完成,耗时: {}ms",
                    System.currentTimeMillis() - requestStartTime);

            // 检查响应状态码
            log.info("ChatGPT 5.2 等待服务器响应...");
            long responseStartTime = System.currentTimeMillis();
            int responseCode = connection.getResponseCode();
            log.info("ChatGPT 5.2 收到响应状态码: {}, 耗时: {}ms",
                    responseCode, System.currentTimeMillis() - responseStartTime);

            if (responseCode != 200) {
                String errorMsg = "ChatGPT 5.2 API 请求失败,状态码: " + responseCode;
                // 尝试读取错误信息
                try (BufferedReader errorReader = new BufferedReader(
                        new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8))) {
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    log.error("{}, 错误详情: {}", errorMsg, errorResponse.toString());
                } catch (Exception e) {
                    log.error(errorMsg, e);
                }
                throw new RuntimeException(errorMsg);
            }

            // 读取响应流
            reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8));

            String line;
            StringBuilder fullText = new StringBuilder();
            long lastDataTime = System.currentTimeMillis();
            final long MAX_IDLE_TIME = 120000; // 120秒无数据则超时
            boolean responseCompleted = false;

            while ((line = reader.readLine()) != null) {
                lastDataTime = System.currentTimeMillis();

                // 检查空行
                if (line.trim().isEmpty()) {
                    continue;
                }

                // 跳过事件类型行
                if (line.startsWith("event:")) {
                    String eventType = line.substring(6).trim();
                    log.debug("收到事件类型: {}", eventType);
                    continue;
                }

                // 处理数据行
                if (line.startsWith("data:")) {
                    String data = line.substring(5).trim();

                    // 检查是否是结束标记
                    if ("[DONE]".equals(data)) {
                        log.info("ChatGPT 5.2 流式响应完成");
                        responseCompleted = true;
                        break;
                    }

                    try {
                        JsonNode jsonNode = objectMapper.readTree(data);
                        String eventType = jsonNode.path("type").asText();

                        // 处理文本增量
                        if ("response.output_text.delta".equals(eventType)) {
                            String delta = jsonNode.path("delta").asText();
                            fullText.append(delta);
                            emitter.send(delta);
                            log.debug("收到消息片段: {}", delta);
                        }

                        // 处理完成事件
                        if ("response.output_text.done".equals(eventType)) {
                            String completeText = jsonNode.path("text").asText();
                            log.info("完整内容: {}", completeText);

                            log.info("完整响应长度: {}", completeText.length());

                            // 扣减权益
                            int textLength = completeText.replaceAll("\\s", "").length();
                            log.info("截取后长度: {}", textLength);
                            log.info("截取后内容: {}", completeText.replaceAll("\\s", ""));

                            if (textLength > 0 && chatRequest.getUserId() != null) {
                                try {
                                    String aiSceneType = AiSceneType.getCodeByValue(chatRequest.getType());
                                    String remark = StringUtils.isEmpty(aiSceneType) ? getPromptTemplateName("AI" + chatRequest.getType())  : aiSceneType;
                                    int actualDeduct = aiRightService.deductChatRightsFlexible(
                                            chatRequest.getUserId(),
                                            textLength,
                                            remark,
                                            completeText
                                    );
                                    log.info("对话权益扣减完成,用户ID: {}, 实际扣减: {}", chatRequest.getUserId(), actualDeduct);
                                    log.info("DEDUCT_CHAT_SUCCESS,deductChatCount:" + textLength + ";userId:" + chatRequest.getUserId() + ";type:" + remark + ";currentTime:" + DateUtils.getTime());

                                } catch (Exception e) {
                                    log.error("对话权益扣减失败,用户ID: {}",
                                            chatRequest.getUserId(), e);
                                }
                            }
                        }

                        // 处理响应完成
                        if ("response.completed".equals(eventType)) {
                            JsonNode usage = jsonNode.path("response").path("usage");
                            log.info("使用统计: {}", usage);
                            responseCompleted = true;
                            log.info("收到 response.completed 事件,准备结束流");
                            break;
                        }

                    } catch (Exception e) {
                        log.warn("解析 JSON 数据失败: {}", data, e);
                    }
                }

                // 检查是否超时
                if (System.currentTimeMillis() - lastDataTime > MAX_IDLE_TIME) {
                    log.warn("ChatGPT 5.2 响应超时,超过{}ms无数据", MAX_IDLE_TIME);
                    break;
                }
            }

            if (!responseCompleted) {
                log.warn("ChatGPT 5.2 流式响应未正常完成");
            }

            // 完成响应
            emitter.complete();
            log.info("ChatGPT 5.2 消息结束,完整消息长度: {}", fullText.length());

        } finally {
            // 关闭资源
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception e) {
                    log.error("关闭 reader 失败", e);
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String getPromptTemplateName(String category) {
        PromptTemplateVo promptTemplateVo = promptTemplateService.queryByCategory(category);
        if (Objects.isNull(promptTemplateVo) || StringUtils.isEmpty(promptTemplateVo.getTemplateContent())) {
            return "NEW_CHAT_TALK";
        }
        return promptTemplateVo.getTemplateName();
    }

    /**
     * 构建请求体
     */
    private String buildRequestBody(ChatRequest chatRequest, String modelName) throws Exception {
        StringBuilder inputMessages = new StringBuilder();
        inputMessages.append("[\n");

        // 添加历史对话消息
        if (chatRequest.getMessages() != null && !chatRequest.getMessages().isEmpty()) {
            for (int i = 0; i < chatRequest.getMessages().size(); i++) {
                Message message = chatRequest.getMessages().get(i);

                if (message.getContent() == null || String.valueOf(message.getContent()).trim().isEmpty()) {
                    continue;
                }

                String role = message.getRole();
                String content = escapeJson(String.valueOf(message.getContent()));

                inputMessages.append(String.format("""
                        {
                            "role": "%s",
                            "content": "%s"
                        }""", role, content));

                if (i < chatRequest.getMessages().size() - 1) {
                    inputMessages.append(",\n");
                }
            }
        }

        // 添加当前用户消息
        if (chatRequest.getPrompt() != null && !chatRequest.getPrompt().trim().isEmpty()) {
            if (inputMessages.length() > 2) {
                inputMessages.append(",\n");
            }
            inputMessages.append(String.format("""
                    {
                        "role": "user",
                        "content": "%s"
                    }""", escapeJson(chatRequest.getPrompt())));
        }

        inputMessages.append("\n]");
        String uuid = (chatRequest.getUuid() == null) ? "" : chatRequest.getUuid().toString();

        String requestBody = String.format("""
                {
                    "model": "%s",
                    "input": %s,
                    "userid": "%s",
                    "stream": true
                }
                """, modelName, inputMessages.toString(), uuid);

        return requestBody;
    }

    /**
     * JSON 字符串转义
     */
    private String escapeJson(String str) {
        if (str == null) {
            return "";
        }
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    public static void main(String[] args) {
        String str = "**情绪判断：**好奇/急迫（只发“618大促”，像是要快速要一套可落地打法）最优回复：618我可以给你一套“流量×转化×客单”的完整作战表，但先确认3个关键点：你做的平台（天猫/京东/抖音等）是哪个？卖的品类/主推款是什么？目前最卡的是流量低还是转化差还是客单低？下一步选择：1）你把「平台+品类+客单价+毛利+库存」发我，我直接出618节奏+活动+投放+页面改版清单2）如果你只想先要模板：我先发你一份618倒排计划表（预热-爆发-返场）3）你要偏内容带货：我出抖音/直播间脚本+货盘+话术（按你的品类定制）";
        System.out.println(str.length());
    }

    @Override
    public String getCategory() {
        return ChatModeType.CHATGPTPRO.getCode();
    }
}