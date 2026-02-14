package org.ruoyi.chat.service.chat.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.ruoyi.chat.enums.ChatModeType;
import org.ruoyi.chat.service.chat.IChatService;
import org.ruoyi.chat.support.ChatServiceHelper;
import org.ruoyi.common.chat.request.ChatRequest;
import org.ruoyi.domain.vo.ChatModelVo;
import org.ruoyi.service.IChatModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * DALL-E 3 文生图模型实现
 * 使用 302.ai 的 images/generations API
 *
 * @author ageerle@163.com
 */
@Service
@Slf4j
public class DallE3ChatImpl implements IChatService {

    @Autowired
    private IChatModelService chatModelService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)  // 图片生成可能需要更长时间
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    @Override
    public SseEmitter chat(ChatRequest chatRequest, SseEmitter emitter) {
        // 获取模型配置
        ChatModelVo chatModelVo = chatModelService.selectModelByName(chatRequest.getModel());
        if (chatModelVo == null) {
            ChatServiceHelper.onStreamError(emitter, "模型配置不存在: " + chatRequest.getModel());
            return emitter;
        }

        try {
            // 发送提示信息
//            emitter.send("🎨 正在生成图片,请稍候...\n\n");

            // 生成图片
            generateImage(chatRequest, emitter, chatModelVo);

        } catch (Exception e) {
            log.error("DALL-E 3 请求失败: {}", e.getMessage(), e);
            ChatServiceHelper.onStreamError(emitter, e.getMessage());
        }

        return emitter;
    }

    /**
     * 生成图片
     */
    private void generateImage(ChatRequest chatRequest, SseEmitter emitter, ChatModelVo chatModelVo) {
        try {
            // 构建请求体
            String requestBody = buildRequestBody(chatRequest, chatModelVo.getModelName());
            log.debug("DALL-E 3 请求体: {}", requestBody);

            // 创建请求
            MediaType mediaType = MediaType.parse("application/json");
            RequestBody body = RequestBody.create(requestBody, mediaType);

            Request request = new Request.Builder()
                    .url(chatModelVo.getApiHost())
                    .method("POST", body)
                    .addHeader("Authorization", "Bearer " + chatModelVo.getApiKey())
                    .addHeader("Content-Type", "application/json")
                    .build();

            // 执行请求
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    log.error("DALL-E 3 请求失败,状态码: {}, 响应体: {}", response.code(), errorBody);
                    emitter.send("❌ 图片生成失败,状态码: " + response.code());
                    emitter.complete();
                    return;
                }

                // 解析响应
                String responseBody = response.body().string();
                log.debug("DALL-E 3 响应: {}", responseBody);

                JsonNode jsonNode = objectMapper.readTree(responseBody);
                JsonNode dataArray = jsonNode.path("data");

                if (dataArray.isArray() && dataArray.size() > 0) {
                    JsonNode firstImage = dataArray.get(0);
                    String imageUrl = firstImage.path("url").asText();
                    String revisedPrompt = firstImage.path("revised_prompt").asText();

                    // 构建响应消息
                    StringBuilder resultMessage = new StringBuilder();
//                    resultMessage.append("✅ 图片生成成功!\n\n");

//                    if (revisedPrompt != null && !revisedPrompt.isEmpty()) {
//                        resultMessage.append("**优化后的提示词:**\n");
//                        resultMessage.append(revisedPrompt).append("\n\n");
//                    }

//                    resultMessage.append("**图片链接:**\n");
//                    resultMessage.append(imageUrl).append("\n\n");

                    // 添加 Markdown 格式的图片显示
//                    resultMessage.append("**预览:**\n");
                    resultMessage.append("![生成的图片](").append(imageUrl).append(")");

                    // 发送结果
                    emitter.send(resultMessage.toString());
                    log.info("DALL-E 3 图片生成成功: {}", imageUrl);

                } else {
                    emitter.send("❌ 未能生成图片,请重试");
                    log.warn("DALL-E 3 响应中没有图片数据");
                }

                emitter.complete();

            } catch (IOException e) {
                log.error("DALL-E 3 请求执行失败", e);
                emitter.send("❌ 图片生成失败: " + e.getMessage());
                emitter.complete();
            }

        } catch (Exception e) {
            log.error("DALL-E 3 生成图片异常", e);
            ChatServiceHelper.onStreamError(emitter, e.getMessage());
        }
    }

    /**
     * 构建请求体
     */
    private String buildRequestBody(ChatRequest chatRequest, String modelName) throws Exception {
        // 获取用户的提示词
        String prompt = chatRequest.getPrompt();
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new IllegalArgumentException("提示词不能为空");
        }

        // 构建请求 JSON
        // 默认参数: n=1, size=1024x1024
        String requestBody = String.format("""
            {
                "prompt": "%s",
                "n": 1,
                "model": "%s",
                "size": "1024x1024"
            }
            """, escapeJson(prompt), modelName);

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

    @Override
    public String getCategory() {
        return ChatModeType.DALLE3.getCode();
    }
}