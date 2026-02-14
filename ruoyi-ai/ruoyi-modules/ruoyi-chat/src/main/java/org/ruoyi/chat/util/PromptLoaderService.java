package org.ruoyi.chat.util;

import jakarta.annotation.PostConstruct;
import org.ruoyi.chat.enums.IndustryEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileCopyUtils;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 提示词加载服务
 */
@Service
public class PromptLoaderService {

    private static final Logger log = LoggerFactory.getLogger(PromptLoaderService.class);

    private static final String PROMPT_BASE_PATH = "prompts/";
    private static final String ANALYZE_FILE = "analyze.txt";
    private static final String GENERATE_FILE = "generate.txt";

    /**
     * 缓存提示词内容
     * key: industry_code + "_" + type (analyze/generate)
     */
    private final Map<String, String> promptCache = new HashMap<>();

    /**
     * 项目启动时预加载所有提示词
     */
    @PostConstruct
    public void init() {
        log.info("开始加载行业提示词...");
        for (IndustryEnum industry : IndustryEnum.values()) {
            try {
                loadPrompts(industry);
                log.info("成功加载行业 [{}] 的提示词", industry.getName());
            } catch (Exception e) {
                log.error("加载行业 [{}] 提示词失败", industry.getName(), e);
            }
        }
        log.info("行业提示词加载完成");
    }

    /**
     * 加载指定行业的提示词
     */
    private void loadPrompts(IndustryEnum industry) throws IOException {
        String analyzePath = PROMPT_BASE_PATH + industry.getDirectory() + "/" + ANALYZE_FILE;
        String generatePath = PROMPT_BASE_PATH + industry.getDirectory() + "/" + GENERATE_FILE;

        String analyzeContent = loadFile(analyzePath);
        String generateContent = loadFile(generatePath);

        String analyzeKey = buildCacheKey(industry.getCode(), "analyze");
        String generateKey = buildCacheKey(industry.getCode(), "generate");

        promptCache.put(analyzeKey, analyzeContent);
        promptCache.put(generateKey, generateContent);
    }

    /**
     * 从类路径加载文件内容
     */
    private String loadFile(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStreamReader reader = new InputStreamReader(
                resource.getInputStream(), StandardCharsets.UTF_8)) {
            return FileCopyUtils.copyToString(reader);
        }
    }

    /**
     * 获取分析提示词
     */
    public String getAnalyzePrompt(Integer industryCode) {
        IndustryEnum industry = IndustryEnum.getByCode(industryCode);
        if (industry == null) {
            throw new IllegalArgumentException("不支持的行业类型: " + industryCode);
        }

        String key = buildCacheKey(industryCode, "analyze");
        String prompt = promptCache.get(key);

        if (prompt == null) {
            log.warn("未找到行业 [{}] 的分析提示词，尝试重新加载", industry.getName());
            try {
                loadPrompts(industry);
                prompt = promptCache.get(key);
            } catch (IOException e) {
                log.error("重新加载提示词失败", e);
                throw new RuntimeException("获取分析提示词失败: " + industry.getName(), e);
            }
        }

        return prompt;
    }

    /**
     * 获取生成提示词
     */
    public String getGeneratePrompt(Integer industryCode) {
        IndustryEnum industry = IndustryEnum.getByCode(industryCode);
        if (industry == null) {
            throw new IllegalArgumentException("不支持的行业类型: " + industryCode);
        }

        String key = buildCacheKey(industryCode, "generate");
        String prompt = promptCache.get(key);

        if (prompt == null) {
            log.warn("未找到行业 [{}] 的生成提示词，尝试重新加载", industry.getName());
            try {
                loadPrompts(industry);
                prompt = promptCache.get(key);
            } catch (IOException e) {
                log.error("重新加载提示词失败", e);
                throw new RuntimeException("获取生成提示词失败: " + industry.getName(), e);
            }
        }

        return prompt;
    }

    /**
     * 重新加载指定行业的提示词（用于动态更新）
     */
    public void reloadPrompts(Integer industryCode) {
        IndustryEnum industry = IndustryEnum.getByCode(industryCode);
        if (industry == null) {
            throw new IllegalArgumentException("不支持的行业类型: " + industryCode);
        }

        try {
            loadPrompts(industry);
            log.info("重新加载行业 [{}] 提示词成功", industry.getName());
        } catch (IOException e) {
            log.error("重新加载行业 [{}] 提示词失败", industry.getName(), e);
            throw new RuntimeException("重新加载提示词失败", e);
        }
    }

    /**
     * 构建缓存key
     */
    private String buildCacheKey(Integer industryCode, String type) {
        return industryCode + "_" + type;
    }

    /**
     * 获取所有已加载的行业
     */
    public Map<Integer, String> getLoadedIndustries() {
        Map<Integer, String> industries = new HashMap<>();
        for (IndustryEnum industry : IndustryEnum.values()) {
            String analyzeKey = buildCacheKey(industry.getCode(), "analyze");
            String generateKey = buildCacheKey(industry.getCode(), "generate");

            if (promptCache.containsKey(analyzeKey) && promptCache.containsKey(generateKey)) {
                industries.put(industry.getCode(), industry.getName());
            }
        }
        return industries;
    }
}