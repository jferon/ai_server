package org.ruoyi.common.chat.response;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ChatGPTTest {

    public static void main(String[] args) {
        // 测试方式1: 直接调用 API（不依赖 Spring Boot）
        testDirectApiCall();

        // 测试方式2: 测试本地 Spring Boot 接口（需要先启动应用）
        // testLocalController();
    }

    /**
     * 方式1: 直接测试 302.ai API
     */
    public static void testDirectApiCall() {
        System.out.println("========== 开始测试 302.ai API ==========");

        HttpURLConnection connection = null;
        BufferedReader reader = null;

        try {
            // API 配置
            String apiUrl = "https://api.302.ai/v1/responses";
            String apiKey = "sk-zb9AHnmCaatyD4hhzKmEC65XS8L1s1reGMPAgWNa9fGEWTBb";
            String model = "gpt-5.2";
            String userMessage = "火锅行业";

            // 创建连接
            URL url = new URL(apiUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);
            connection.setDoInput(true);
            connection.setConnectTimeout(30000); // 30秒连接超时
            connection.setReadTimeout(60000); // 60秒读取超时

            // 构建请求体
            String requestBody = String.format("""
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
                """, model, escapeJson(userMessage));

            System.out.println("发送请求: " + userMessage);
            System.out.println("----------------------------------------");

            // 发送请求
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 读取响应流
            int responseCode = connection.getResponseCode();
            System.out.println("HTTP 状态码: " + responseCode);

            if (responseCode == HttpURLConnection.HTTP_OK) {
                reader = new BufferedReader(new InputStreamReader(
                        connection.getInputStream(), StandardCharsets.UTF_8));

                String line;
                StringBuilder fullText = new StringBuilder();
                ObjectMapper objectMapper = new ObjectMapper();

                System.out.println("开始接收流式响应:");
                System.out.println("----------------------------------------");

                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("event:")) {
                        String eventType = line.substring(6).trim();
                        System.out.println("[事件] " + eventType);
                        continue;
                    }

                    if (line.startsWith("data:")) {
                        String data = line.substring(5).trim();

                        if ("[DONE]".equals(data)) {
                            System.out.println("\n----------------------------------------");
                            System.out.println("[完成] 流式响应结束");
                            break;
                        }

                        try {
                            var jsonNode = objectMapper.readTree(data);
                            String eventType = jsonNode.path("type").asText();

                            // 处理文本增量
                            if ("response.output_text.delta".equals(eventType)) {
                                String delta = jsonNode.path("delta").asText();
                                fullText.append(delta);
                                System.out.print(delta); // 实时打印
                            }

                            // 处理完成事件
                            if ("response.completed".equals(eventType)) {
                                var usage = jsonNode.path("response").path("usage");
                                System.out.println("\n----------------------------------------");
                                System.out.println("[Token统计] " + usage);
                            }

                        } catch (Exception e) {
                            // 忽略 JSON 解析错误
                        }
                    }
                }

                System.out.println("\n========================================");
                System.out.println("完整响应: " + fullText.toString());
                System.out.println("========================================");

            } else {
                // 读取错误信息
                BufferedReader errorReader = new BufferedReader(
                        new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder errorResponse = new StringBuilder();
                String errorLine;
                while ((errorLine = errorReader.readLine()) != null) {
                    errorResponse.append(errorLine);
                }
                System.err.println("API 错误: " + errorResponse.toString());
            }

        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * 方式2: 测试本地 Spring Boot Controller
     * 注意: 需要先启动 Spring Boot 应用
     */
    public static void testLocalController() {
        System.out.println("========== 测试本地 Controller ==========");

        try {
            String localUrl = "http://localhost:8080/api/chat/chatgpt";

            URL url = new URL(localUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);

            // 发送请求
            String requestBody = "{\"message\":\"你好\",\"type\":\"chat\"}";
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 读取 SSE 响应
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));

            String line;
            System.out.println("接收 SSE 事件:");
            System.out.println("----------------------------------------");

            while ((line = reader.readLine()) != null) {
                System.out.println(line);

                // SSE 格式: event: xxx 或 data: xxx
                if (line.startsWith("event: done")) {
                    System.out.println("收到结束事件，测试完成");
                    break;
                }
            }

            reader.close();
            connection.disconnect();

        } catch (Exception e) {
            System.err.println("本地测试失败: " + e.getMessage());
            System.err.println("提示: 请确保 Spring Boot 应用已启动，并且端口为 8080");
            e.printStackTrace();
        }
    }

    /**
     * JSON 字符串转义
     */
    private static String escapeJson(String str) {
        if (str == null) {
            return "";
        }
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
