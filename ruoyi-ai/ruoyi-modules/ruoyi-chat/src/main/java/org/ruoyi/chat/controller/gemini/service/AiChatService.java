package org.ruoyi.chat.controller.gemini.service;

/**
 * AI 聊天/提示词服务
 */
public interface AiChatService {

    /**
     * 获取优化后的提示词（解析并返回 choices[0].message.content）
     *
     * @param prompt 用户输入
     * @param industry 行业
     * @return 模型返回的 content
     */
    String optimizePrompt(String prompt,int industry);
}

