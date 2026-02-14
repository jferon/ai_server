package org.ruoyi.chat.service.chat.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.chat.enums.ChatModeType;
import org.ruoyi.chat.service.chat.IChatService;
import org.ruoyi.chat.support.ChatServiceHelper;
import org.ruoyi.common.chat.entity.chat.Message;
import org.ruoyi.common.chat.request.ChatRequest;
import org.ruoyi.domain.vo.ChatModelVo;
import org.ruoyi.service.IChatModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * GPT-5.2 文件解析模型实现
 * 支持解析网页、PDF、Word、Excel等多种文件格式
 * 使用 302.ai 的 chat/completions API
 *
 * @author ageerle@163.com
 */
@Service
@Slf4j
public class FileParseChatImpl implements IChatService {

    @Autowired
    private IChatModelService chatModelService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    @Override
    public SseEmitter chat(ChatRequest chatRequest, SseEmitter emitter) {
        // 获取模型配置
        ChatModelVo chatModelVo = chatModelService.selectModelByName(chatRequest.getModel());
        if (chatModelVo == null) {
            ChatServiceHelper.onStreamError(emitter, "模型配置不存在: " + chatRequest.getModel());
            return emitter;
        }

        // 如果 messages 中包含 image_url,删除 system 消息
//        if (chatRequest.getMessages() != null && hasImageUrl(chatRequest.getMessages())) {
//            chatRequest.getMessages().removeIf(msg -> "system".equals(msg.getRole()));
//            log.debug("检测到 image_url,已删除 system 消息");
//        }

        // 验证是否有文件URL或用户提示词
        if ((chatRequest.getFileUrls() == null || chatRequest.getFileUrls().isEmpty())
                && (chatRequest.getPrompt() == null || chatRequest.getPrompt().trim().isEmpty())
                && (chatRequest.getMessages() == null || chatRequest.getMessages().isEmpty())) {
            try {
                emitter.send("❌ 请提供文件链接或输入问题\n\n");
                emitter.send("支持的文件格式:\n");
                emitter.send("- 网页链接 (http/https)\n");
                emitter.send("- PDF 文件\n");
                emitter.send("- Word 文档 (.doc, .docx)\n");
                emitter.send("- Excel 表格 (.xls, .xlsx)\n");
                emitter.send("- 纯文本文件 (.txt)\n\n");
                emitter.send("使用示例:\n");
                emitter.send("总结下这篇文章 https://news.302.ai/?p=6702\n");
                emitter.send("分析下这个PDF文件 https://example.com/document.pdf");
                emitter.complete();
            } catch (Exception e) {
                log.error("发送提示信息失败", e);
            }
            return emitter;
        }

        // 异步处理流式响应
        executorService.execute(() -> {
            try {
                streamChatResponse(chatRequest, emitter, chatModelVo);
            } catch (Exception e) {
                log.error("GPT-5.2 文件解析请求失败: {}", e.getMessage(), e);
                ChatServiceHelper.onStreamError(emitter, e.getMessage());
            }
        });

        return emitter;
    }

    /**
     * 处理流式聊天响应
     */
    private void streamChatResponse(ChatRequest chatRequest, SseEmitter emitter, ChatModelVo chatModelVo) {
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
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(120000);

            // 构建请求体
            String requestBody = buildRequestBody(chatRequest, chatModelVo.getModelName());
            log.debug("GPT-5.2 文件解析请求体: {}", requestBody);

            // 发送请求
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 检查响应状态码
            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                String errorMsg = "GPT-5.2 文件解析 API 请求失败,状态码: " + responseCode;
                log.error(errorMsg);
                emitter.send(errorMsg);
                emitter.complete();
                return;
            }

            // 读取响应流
            reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8));

            String line;
            StringBuilder fullText = new StringBuilder();

            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("event:")) {
                    continue;
                }

                if (line.startsWith("data: ")) {
                    String data = line.substring(6).trim();

                    if ("[DONE]".equals(data)) {
                        log.info("GPT-5.2 文件解析流式响应完成");
                        break;
                    }

                    try {
                        JsonNode jsonNode = objectMapper.readTree(data);
                        JsonNode choices = jsonNode.path("choices");
                        if (choices.isArray() && choices.size() > 0) {
                            JsonNode firstChoice = choices.get(0);
                            JsonNode delta = firstChoice.path("delta");

                            if (delta.has("content")) {
                                String content = delta.path("content").asText();
                                if (content != null && !content.isEmpty()) {
                                    fullText.append(content);
                                    emitter.send(content);
                                    log.debug("收到消息片段: {}", content);
                                }
                            }

                            String finishReason = firstChoice.path("finish_reason").asText(null);
                            if (finishReason != null && !"null".equals(finishReason)) {
                                log.info("响应完成,原因: {}", finishReason);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("解析 JSON 数据失败: {}", data, e);
                    }
                }
            }

            emitter.complete();
            log.info("GPT-5.2 文件解析消息结束,完整消息长度: {}", fullText.length());

        } catch (Exception e) {
            log.error("GPT-5.2 文件解析流式聊天异常", e);
            ChatServiceHelper.onStreamError(emitter, e.getMessage());
        } finally {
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

    /**
     * 构建请求体 — 使用 ObjectMapper 保证 JSON 序列化正确
     *
     * 策略:
     *   1. 如果前端 messages 已经包含结构化内容(如 image_url),直接透传
     *   2. 否则回退到从 fileUrls + prompt 构建
     */
    private String buildRequestBody(ChatRequest chatRequest, String modelName) throws Exception {
        String uuid = (chatRequest.getUuid() == null) ? "" : chatRequest.getUuid().toString();

        // ========== 优先使用前端传来的 messages ==========
        boolean hasFrontendMessages = chatRequest.getMessages() != null
                && !chatRequest.getMessages().isEmpty()
                && hasUserMessageWithContent(chatRequest.getMessages());

        if (hasFrontendMessages) {
            return buildFromFrontendMessages(chatRequest, modelName, uuid);
        }

        // ========== 回退:从 fileUrls + prompt 自行构建 ==========
        return buildFromFileUrlsAndPrompt(chatRequest, modelName, uuid);
    }

    /**
     * 检查 messages 中是否存在有实际内容的 user 消息
     */
    private boolean hasUserMessageWithContent(List<Message> messages) {
        for (Message msg : messages) {
            if ("user".equals(msg.getRole()) && msg.getContent() != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查 messages 中是否包含 image_url
     */
    private boolean hasImageUrl(List<Message> messages) {
        for (Message msg : messages) {
            if (msg.getContent() == null) {
                continue;
            }

            // 如果 content 是 List 类型(结构化内容)
            if (msg.getContent() instanceof List) {
                try {
                    List<?> contentList = (List<?>) msg.getContent();
                    for (Object item : contentList) {
                        if (item instanceof Map) {
                            Map<?, ?> contentMap = (Map<?, ?>) item;
                            if ("image_url".equals(contentMap.get("type"))) {
                                return true;
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("检查 image_url 时出错", e);
                }
            }
        }
        return false;
    }

    /**
     * 方式一:直接使用前端已构建好的 messages（透传结构化内容）
     *
     * 前端发来的 content 可能是:
     *   - String  (纯文本)
     *   - List<Map> (包含 text / image_url 的数组)
     *
     * 使用 ObjectMapper 序列化可以正确处理这两种情况。
     */
    private String buildFromFrontendMessages(ChatRequest chatRequest, String modelName, String uuid) throws Exception {
        List<Map<String, Object>> messagesList = new ArrayList<>();

        for (Message message : chatRequest.getMessages()) {
            if (message.getContent() == null) {
                continue;
            }
            // 跳过空字符串内容
            if (message.getContent() instanceof String
                    && ((String) message.getContent()).trim().isEmpty()) {
                continue;
            }

            Map<String, Object> msgMap = new LinkedHashMap<>();
            msgMap.put("role", message.getRole());
            msgMap.put("content", message.getContent()); // 保持原始类型,ObjectMapper 会正确序列化
            messagesList.add(msgMap);
        }

        Map<String, Object> requestMap = new LinkedHashMap<>();
        requestMap.put("model", modelName);
        requestMap.put("stream", true);
        requestMap.put("userid", uuid);
        requestMap.put("messages", messagesList);

        return objectMapper.writeValueAsString(requestMap);
    }

    /**
     * 方式二:从 fileUrls + prompt 构建(兼容旧逻辑 / 无前端 messages 的场景)
     */
    private String buildFromFileUrlsAndPrompt(ChatRequest chatRequest, String modelName, String uuid) throws Exception {
        List<Map<String, Object>> contentItems = new ArrayList<>();

        // 添加文件URL
        if (chatRequest.getFileUrls() != null) {
            for (String fileUrl : chatRequest.getFileUrls()) {
                if (fileUrl != null && !fileUrl.trim().isEmpty()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("type", "text");
                    item.put("text", fileUrl.trim());
                    contentItems.add(item);
                }
            }
        }

        // 添加用户提示词
        if (chatRequest.getPrompt() != null && !chatRequest.getPrompt().trim().isEmpty()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "text");
            item.put("text", chatRequest.getPrompt().trim());
            contentItems.add(item);
        }

        // 构建 user message
        Map<String, Object> userMessage = new LinkedHashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", contentItems);

        List<Map<String, Object>> messagesList = new ArrayList<>();
        messagesList.add(userMessage);

        // 构建完整请求体
        Map<String, Object> requestMap = new LinkedHashMap<>();
        requestMap.put("model", modelName);
        requestMap.put("stream", true);
        requestMap.put("userid", uuid);
        requestMap.put("messages", messagesList);

        return objectMapper.writeValueAsString(requestMap);
    }

    @Override
    public String getCategory() {
        return ChatModeType.FILEPARSE.getCode();
    }
}