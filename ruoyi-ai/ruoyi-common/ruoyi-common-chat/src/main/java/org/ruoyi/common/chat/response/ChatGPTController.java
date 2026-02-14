package org.ruoyi.common.chat.response;

import cn.dev33.satoken.annotation.SaIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/api/chat")
public class ChatGPTController {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    // 配置项
    private static final String API_URL = "https://api.302.ai/v1/responses";
    private static final String API_KEY = "sk-zb9AHnmCaatyD4hhzKmEC65XS8L1s1reGMPAgWNa9fGEWTBb";
    private static final String MODEL = "gpt-5.2";

    @SaIgnore
    @PostMapping(value = "/chatgpt", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sseChat(@RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(0L); // 无超时限制

        executorService.execute(() -> {
            try {
                streamChatResponse(request.getMessage(), emitter);
            } catch (Exception e) {
                log.error("Stream chat error", e);
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    private void streamChatResponse(String userMessage, SseEmitter emitter) throws Exception {
        HttpURLConnection connection = null;
        BufferedReader reader = null;

        try {
            // 创建连接
            URL url = new URL(API_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + API_KEY);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);
            connection.setDoInput(true);

            // 构建请求体
            String requestBody = buildRequestBody(userMessage);

            // 发送请求
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 读取响应流
            reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8));

            String line;
            StringBuilder fullText = new StringBuilder();

            while ((line = reader.readLine()) != null) {
                if (line.startsWith("event:")) {
                    // 可以根据需要处理不同的事件类型
                    continue;
                }

                if (line.startsWith("data:")) {
                    String data = line.substring(5).trim();

                    // 检查是否是结束标记
                    if ("[DONE]".equals(data)) {
                        emitter.send(SseEmitter.event()
                                .name("done")
                                .data("Stream completed"));
                        break;
                    }

                    try {
                        JsonNode jsonNode = objectMapper.readTree(data);
                        String eventType = jsonNode.path("type").asText();

                        // 处理文本增量
                        if ("response.output_text.delta".equals(eventType)) {
                            String delta = jsonNode.path("delta").asText();
                            fullText.append(delta);

                            // 发送增量文本到客户端
                            emitter.send(SseEmitter.event()
                                    .name("message")
                                    .data(delta));
                        }

                        // 处理完成事件
                        if ("response.output_text.done".equals(eventType)) {
                            String completeText = jsonNode.path("text").asText();
                            emitter.send(SseEmitter.event()
                                    .name("complete")
                                    .data(completeText));
                        }

                        // 处理响应完成
                        if ("response.completed".equals(eventType)) {
                            JsonNode usage = jsonNode.path("response").path("usage");
                            emitter.send(SseEmitter.event()
                                    .name("metadata")
                                    .data(objectMapper.writeValueAsString(usage)));
                        }

                    } catch (Exception e) {
                        log.warn("Error parsing JSON: {}", data, e);
                    }
                }
            }

            emitter.complete();

        } catch (Exception e) {
            log.error("Error in stream chat", e);
            emitter.completeWithError(e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception e) {
                    log.error("Error closing reader", e);
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String buildRequestBody(String userMessage) throws Exception {
        String json = String.format("""
            {
                "model": "%s",
                "input": [
                    {
                        "role": "user",
                        "content": "%s"
                    }
                ],
                "stream": true
            }
            """, MODEL, escapeJson(userMessage));

        return json;
    }

    private String escapeJson(String str) {
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // 请求实体类
    public static class ChatRequest {
        private String message;
        private String type;

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }
    }

}
