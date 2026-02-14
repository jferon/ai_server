package org.ruoyi.chat.service.chat.proxy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.chat.service.chat.IChatCostService;
import org.ruoyi.chat.service.chat.IChatService;
import org.ruoyi.chat.support.DelegatingEmitter;
import org.ruoyi.common.chat.entity.chat.Message;
import org.ruoyi.common.chat.request.ChatRequest;
import org.ruoyi.common.core.service.BaseContext;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * 统一计费代理类
 * 自动处理所有ChatService的AI回复保存和计费逻辑
 */
@Slf4j
@RequiredArgsConstructor
public class BillingChatServiceProxy implements IChatService {

    private final IChatService delegate;
    private final IChatCostService chatCostService;

    @Override
    public SseEmitter chat(ChatRequest chatRequest, SseEmitter emitter) {
        // 在AI回复开始前检查余额是否充足
        // TODO 扣费逻辑走自己公司内部规则 hanansheng 2026.02.05
        /**if (!chatCostService.checkBalanceSufficient(chatRequest)) {
            String errorMsg = "余额不足,无法使用AI服务,请充值后再试";
            log.warn("余额不足阻止AI回复,用户ID: {}, 模型: {}",
                    chatRequest.getUserId(), chatRequest.getModel());
            try {
                emitter.send(errorMsg);
                emitter.complete();
            } catch (IOException e) {
                log.error("推送流异常,用户ID: {}, 模型: {}",
                        chatRequest.getUserId(), chatRequest.getModel());
                emitter.complete();
                throw new RuntimeException(errorMsg);
            }
            return emitter;
        } **/

        log.debug("余额检查通过,开始AI回复,用户ID: {}, 模型: {}",
                chatRequest.getUserId(), chatRequest.getModel());

        // 创建增强的SseEmitter,自动收集AI回复
        BillingSseEmitter billingEmitter = new BillingSseEmitter(emitter, chatRequest, chatCostService);

        try {
            // 调用实际的聊天服务
            return delegate.chat(chatRequest, billingEmitter);
        } catch (Exception e) {
            log.error("聊天服务执行失败", e);
            throw e;
        }
    }

    @Override
    public String getCategory() {
        return delegate.getCategory();
    }

    /**
     * 增强的SseEmitter,自动处理AI回复的保存和计费
     */
    private static class BillingSseEmitter extends SseEmitter implements DelegatingEmitter {
        private final SseEmitter delegate;
        private final ChatRequest chatRequest;
        private final IChatCostService chatCostService;
        private final StringBuilder aiResponseBuilder = new StringBuilder();
        private final AtomicBoolean completed = new AtomicBoolean(false);
        private int sendCount = 0;

        // 🔧 添加构造函数
        public BillingSseEmitter(SseEmitter delegate, ChatRequest chatRequest, IChatCostService chatCostService) {
            super(delegate.getTimeout());
            this.delegate = delegate;
            this.chatRequest = chatRequest;
            this.chatCostService = chatCostService;
        }

        @Override
        public void send(Object object) throws IOException {
            sendCount++;
            log.info("🔍 [BILLING] 第 {} 次调用 send(), object类型: {}", sendCount, object.getClass().getName());
            log.debug("🔍 [BILLING] 第 {} 次 send() 原始内容: {}", sendCount, object);

            // 先发送给前端
            delegate.send(object);
            log.info("🔍 [BILLING] 第 {} 次 delegate.send() 成功", sendCount);

            // 提取AI回复内容并累积
            String content = extractContentFromSseData(object);
            log.info("🔍 [BILLING] 第 {} 次 extractContentFromSseData() 返回: {}", sendCount,
                    content != null ? "长度=" + content.length() : "null");
            log.debug("🔍 [BILLING] 第 {} 次提取的内容: {}", sendCount, content);

            if (content != null && !content.trim().isEmpty()) {
                aiResponseBuilder.append(content);
                log.info("🔍 [BILLING] 第 {} 次累积成功,当前总长度: {}", sendCount, aiResponseBuilder.length());
                log.debug("🔍 [BILLING] 当前累积内容: {}", aiResponseBuilder.toString());
            } else {
                log.warn("🔍 [BILLING] ⚠️ 第 {} 次提取内容为空,未累积!", sendCount);
            }
        }

        @Override
        public void complete() {
            log.info("🔍 [BILLING] 调用 complete(),当前状态: completed={}", completed.get());

            if (completed.compareAndSet(false, true)) {
                log.info("🔍 [BILLING] ✅ 首次 complete,开始保存数据");
                log.info("🔍 [BILLING] 总共调用 send() 次数: {}", sendCount);
                log.info("🔍 [BILLING] 累积内容总长度: {}", aiResponseBuilder.length());
                log.debug("🔍 [BILLING] 完整累积内容: {}", aiResponseBuilder.toString());

                try {
                    // AI回复完成,保存消息和计费
                    saveAiResponseAndBilling();
                    log.info("🔍 [BILLING] ✅ saveAiResponseAndBilling() 执行成功");

                    delegate.complete();
                    log.info("🔍 [BILLING] ✅ delegate.complete() 执行成功");
                } catch (Exception e) {
                    log.error("🔍 [BILLING] ❌ complete() 执行异常", e);
                    delegate.completeWithError(e);
                }
            } else {
                log.warn("🔍 [BILLING] ⚠️ 重复调用 complete(),已忽略");
            }
        }

        @Override
        public void completeWithError(Throwable ex) {
            log.error("🔍 [BILLING] 调用 completeWithError(): {}", ex.getMessage(), ex);

            if (completed.compareAndSet(false, true)) {
                log.warn("🔍 [BILLING] ⚠️ 因错误结束,跳过计费");
                log.info("🔍 [BILLING] 总共调用 send() 次数: {}", sendCount);
                log.info("🔍 [BILLING] 累积内容长度: {}", aiResponseBuilder.length());

                delegate.completeWithError(ex);
            }
        }

        private void saveAiResponseAndBilling() {
            String aiResponse = aiResponseBuilder.toString().trim();
            log.info("🔍 [BILLING] saveAiResponseAndBilling() 开始");
            log.info("🔍 [BILLING] AI回复长度: {}", aiResponse.length());
            log.debug("🔍 [BILLING] AI回复内容: {}", aiResponse);

            if (aiResponse.isEmpty()) {
                log.warn("🔍 [BILLING] ⚠️ AI回复内容为空,跳过保存和计费");
                return;
            }

            try {
                // 创建AI回复的ChatRequest
                ChatRequest aiChatRequest = new ChatRequest();
                aiChatRequest.setUserId(chatRequest.getUserId());
                aiChatRequest.setSessionId(chatRequest.getSessionId());
                aiChatRequest.setRole(Message.Role.ASSISTANT.getName());
                aiChatRequest.setModel(chatRequest.getModel());
                aiChatRequest.setPrompt(aiResponse);

                // 设置会话token供异步线程使用
                if (chatRequest.getToken() != null) {
                    BaseContext.setCurrentToken(chatRequest.getToken());
                }

                log.info("🔍 [BILLING] 准备保存AI消息,用户ID: {}, 会话ID: {}, 内容长度: {}",
                        chatRequest.getUserId(), chatRequest.getSessionId(), aiResponse.length());

                // 保存AI回复消息
                chatCostService.saveMessage(aiChatRequest);
                log.info("🔍 [BILLING] ✅ saveMessage() 执行成功");

                // 发布计费事件
                chatCostService.publishBillingEvent(aiChatRequest);
                log.info("🔍 [BILLING] ✅ publishBillingEvent() 执行成功");

            } catch (Exception e) {
                log.error("🔍 [BILLING] ❌ 保存AI回复和计费失败,用户ID: {}, 会话ID: {}",
                        chatRequest.getUserId(), chatRequest.getSessionId(), e);
            }
        }

        /**
         * 从SSE数据中提取AI回复内容
         */
        private String extractContentFromSseData(Object sseData) {
            log.debug("🔍 [BILLING] extractContentFromSseData() 输入: {}", sseData);

            if (sseData == null) {
                log.debug("🔍 [BILLING] sseData 为 null");
                return null;
            }

            String dataStr = sseData.toString();
            log.debug("🔍 [BILLING] dataStr: {}", dataStr);

            // 过滤明显的控制信号
            if (isControlSignal(dataStr)) {
                log.debug("🔍 [BILLING] 识别为控制信号,跳过");
                return null;
            }

            // 策略1: 直接字符串内容
            String directContent = extractDirectContent(dataStr);
            if (directContent != null) {
                log.debug("🔍 [BILLING] 策略1成功: directContent = {}", directContent);
                return directContent;
            }

            // 策略2: 解析JSON格式
            String jsonContent = extractJsonContent(dataStr);
            if (jsonContent != null) {
                log.debug("🔍 [BILLING] 策略2成功: jsonContent = {}", jsonContent);
                return jsonContent;
            }

            // 策略3: SSE事件格式解析
            String sseContent = extractSseEventContent(dataStr);
            if (sseContent != null) {
                log.debug("🔍 [BILLING] 策略3成功: sseContent = {}", sseContent);
                return sseContent;
            }

            // 策略4: 兜底策略
            if (isPureTextContent(dataStr)) {
                log.debug("🔍 [BILLING] 策略4成功: pureText = {}", dataStr);
                return dataStr;
            }

            log.warn("🔍 [BILLING] ⚠️ 所有策略都未匹配,返回 null");
            return null;
        }

        /**
         * 判断是否为控制信号
         */
        private boolean isControlSignal(String data) {
            if (data == null || data.trim().isEmpty()) {
                return true;
            }

            String trimmed = data.trim();
            return "[DONE]".equals(trimmed)
                    || "null".equals(trimmed)
                    || trimmed.startsWith("event:")
                    || trimmed.startsWith("id:")
                    || trimmed.startsWith("retry:");
        }

        /**
         * 优化后的判断逻辑
         */
        private String extractDirectContent(String data) {
            // 移除了 !data.contains("[") 的限制，只拦截可能是 JSON 的 "{"
            if (!data.isEmpty() && data.length() < 10000 && !data.startsWith("{")) {
                return data;
            }
            return null;
        }

        /**
         * 提取JSON格式内容
         */
        private String extractJsonContent(String data) {
            try {
                // 简化的JSON解析
                if (data.contains("\"content\":")) {
                    return parseContentFromJson(data);
                }
            } catch (Exception e) {
                log.debug("JSON解析失败: {}", e.getMessage());
            }
            return null;
        }

        /**
         * 提取SSE事件格式内容
         */
        private String extractSseEventContent(String data) {
            if (data.startsWith("data:")) {
                String jsonPart = data.substring(5).trim();
                return extractJsonContent(jsonPart);
            }
            return null;
        }

        /**
         * 判断是否为纯文本内容
         */
        private boolean isPureTextContent(String data) {
            return data != null
                    && !data.trim().isEmpty()
                    && !data.startsWith("{") // 只要不是以 { 开头，通常就是普通文本或 Markdown
                    && !data.contains("data:")
                    && data.length() < 10000;
        }

        /**
         * 从事件字符串中解析内容
         */
        private String parseContentFromEventString(String eventString) {
            if (eventString.contains("data:")) {
                int dataIndex = eventString.indexOf("data:");
                String dataContent = eventString.substring(dataIndex + 5).trim();
                return parseContentFromJson(dataContent);
            }
            return null;
        }

        /**
         * 从JSON字符串中解析内容
         */
        private String parseContentFromJson(String jsonStr) {
            if (jsonStr.contains("\"content\":\"")) {
                int startIndex = jsonStr.indexOf("\"content\":\"") + 11;
                int endIndex = jsonStr.indexOf("\"", startIndex);
                if (endIndex > startIndex) {
                    return jsonStr.substring(startIndex, endIndex);
                }
            }
            return null;
        }

        // 委托其他方法到原始emitter
        @Override
        public void onCompletion(Runnable callback) {
            delegate.onCompletion(callback);
        }

        @Override
        public void onError(Consumer<Throwable> callback) {
            delegate.onError(callback);
        }

        @Override
        public void onTimeout(Runnable callback) {
            delegate.onTimeout(callback);
        }

        @Override
        public Object getDelegate() {
            return delegate;
        }
    }
}