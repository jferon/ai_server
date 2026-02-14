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
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SeeD-ream 图片处理模型实现
 * 使用 302.ai 的 doubao/images/generations API
 * 支持图生图、图片编辑等功能
 *
 * @author ageerle@163.com
 */
@Service
@Slf4j
public class SeedreamChatImpl implements IChatService {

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
            // 验证是否有图片URL
            if (chatRequest.getFileUrls() == null || chatRequest.getFileUrls().isEmpty()) {
                emitter.send("❌ SeeDream 模型需要上传图片才能使用\n\n");
                emitter.send("请上传至少一张图片,然后输入处理指令,例如:\n");
//                emitter.send("- 将图1的服装换为图2的服装\n");
//                emitter.send("- 改变图片风格为油画\n");
//                emitter.send("- 去除背景\n");
                emitter.complete();
                return emitter;
            }

//            emitter.send("🎨 正在处理用户图片,请稍候...\n\n"+chatRequest.getFileUrls().get(0));
            // 发送提示信息
//            emitter.send("🎨 正在处理图片,请稍候...\n\n");

            // 处理图片
            processImage(chatRequest, emitter, chatModelVo);

        } catch (Exception e) {
            log.error("SeeD-ream 请求失败: {}", e.getMessage(), e);
            ChatServiceHelper.onStreamError(emitter, e.getMessage());
        }

        return emitter;
    }

    /**
     * 处理图片
     */
    private void processImage(ChatRequest chatRequest, SseEmitter emitter, ChatModelVo chatModelVo) {
        try {
            // 构建请求体
            String requestBody = buildRequestBody(chatRequest, chatModelVo.getModelName());
            log.debug("SeeD-ream 请求体: {}", requestBody);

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
                    log.error("SeeD-ream 请求失败,状态码: {}, 响应体: {}", response.code(), errorBody);
                    emitter.send("❌ 图片处理失败,状态码: " + response.code() + "\n");
                    if (!errorBody.isEmpty()) {
                        emitter.send("错误信息: " + errorBody);
                    }
                    emitter.complete();
                    return;
                }

                // 解析响应
                String responseBody = response.body().string();
                log.debug("SeeD-ream 响应: {}", responseBody);

                JsonNode jsonNode = objectMapper.readTree(responseBody);
                JsonNode dataArray = jsonNode.path("data");

                if (dataArray.isArray() && dataArray.size() > 0) {
                    JsonNode firstImage = dataArray.get(0);
                    String imageUrl = firstImage.path("url").asText();

                    // 获取使用信息
                    JsonNode usage = jsonNode.path("usage");
                    int generatedImages = usage.path("generated_images").asInt(1);

                    // 构建响应消息
                    StringBuilder resultMessage = new StringBuilder();
//                    resultMessage.append("✅ 原图片处理成功!\n\n");
//                    resultMessage.append(chatRequest.getFileUrls().get(0)).append("\n\n");
                    resultMessage.append("![原图片处理成功](").append(chatRequest.getFileUrls().get(0)).append(")").append("\n\n");

//                    resultMessage.append("**处理指令:**\n");
                    resultMessage.append(chatRequest.getPrompt()).append("\n\n");

//                    resultMessage.append("**输入图片数量:** ").append(chatRequest.getFileUrls().size()).append(" 张\n");
//                    resultMessage.append("**生成图片数量:** ").append(generatedImages).append(" 张\n\n");

//                    resultMessage.append("**结果图片:**\n");
//                    resultMessage.append(imageUrl).append("\n\n");

                    // 添加 Markdown 格式的图片显示
//                    resultMessage.append("**预览:**\n");
                    resultMessage.append("![处理后的图片](").append(imageUrl).append(")");

                    // 发送结果
                    emitter.send(resultMessage.toString());
                    log.info("SeeD-ream 图片处理成功: {}", imageUrl);

                } else {
                    emitter.send("❌ 未能生成图片,请重试");
                    log.warn("SeeD-ream 响应中没有图片数据");
                }

                emitter.complete();

            } catch (IOException e) {
                log.error("SeeD-ream 请求执行失败", e);
                emitter.send("❌ 图片处理失败: " + e.getMessage());
                emitter.complete();
            }

        } catch (Exception e) {
            log.error("SeeD-ream 处理图片异常", e);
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
            throw new IllegalArgumentException("处理指令不能为空");
        }

        // 获取图片URL列表
        List<String> fileUrls = chatRequest.getFileUrls();
        if (fileUrls == null || fileUrls.isEmpty()) {
            throw new IllegalArgumentException("至少需要一张图片");
        }

        // 构建图片URL数组的JSON字符串
        StringBuilder imageArray = new StringBuilder();
        imageArray.append("[\n");
        for (int i = 0; i < fileUrls.size(); i++) {
            imageArray.append("        \"").append(escapeJson(fileUrls.get(i))).append("\"");
            if (i < fileUrls.size() - 1) {
                imageArray.append(",");
            }
            imageArray.append("\n");
        }
        imageArray.append("    ]");

        // 构建请求 JSON
        // 默认参数:
        // - sequential_image_generation: disabled (禁用顺序图片生成)
        // - size: 2K (图片尺寸)
        // - watermark: false (不添加水印)
        String requestBody = String.format("""
            {
                "model": "%s",
                "prompt": "%s",
                "image": %s,
                "sequential_image_generation": "disabled",
                "size": "2K",
                "watermark": false
            }
            """, modelName, escapeJson(prompt), imageArray.toString());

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
        return ChatModeType.SEEDREAM.getCode();
    }
}