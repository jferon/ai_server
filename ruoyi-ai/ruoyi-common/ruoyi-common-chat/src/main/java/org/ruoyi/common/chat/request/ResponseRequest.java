package org.ruoyi.common.chat.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.ruoyi.common.chat.entity.chat.Message;

import java.util.List;
import java.util.Map;

/**
 * 响应请求对象 (用于302.ai风格的Responses API)
 *
 * @author your-email@example.com
 * @date 2025-01-20
 */
@Data
public class ResponseRequest {

    /**
     * 模型名称
     */
    @NotEmpty(message = "模型名称不能为空")
    private String model;

    /**
     * 输入消息列表
     */
    @NotEmpty(message = "输入消息不能为空")
    private List<Message> input;

    /**
     * 是否开启流式输出
     */
    @NotNull(message = "stream参数不能为空")
    private Boolean stream = true;

    /**
     * 温度参数 (0-2)
     */
    private Double temperature = 1.0;

    /**
     * top_p参数
     */
    private Double topP = 0.98;

    /**
     * 最大输出token数
     */
    private Integer maxOutputTokens;

    /**
     * 推理努力程度 (none, low, medium, high)
     */
    private String reasoningEffort = "none";

    /**
     * 文本详细程度 (low, medium, high)
     */
    private String textVerbosity = "medium";

    /**
     * 是否并行调用工具
     */
    private Boolean parallelToolCalls = true;

    /**
     * 工具选择策略
     */
    private String toolChoice = "auto";

    /**
     * 可用工具列表
     */
    private List<Map<String, Object>> tools;

    /**
     * 是否存储对话
     */
    private Boolean store = true;

    /**
     * 用户标识
     */
    private String user;

    /**
     * 元数据
     */
    private Map<String, Object> metadata;

    /**
     * 会话ID (内部使用)
     */
    private Long sessionId;

    /**
     * 用户ID (内部使用)
     */
    private Long userId;

    /**
     * 知识库ID (内部使用)
     */
    private String kid;

    /**
     * 会话令牌 (内部使用)
     */
    private String token;
}