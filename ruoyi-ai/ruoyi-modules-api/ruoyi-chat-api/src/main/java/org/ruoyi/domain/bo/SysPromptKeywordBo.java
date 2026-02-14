package org.ruoyi.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 提示词关键词业务对象 sys_prompt_keyword
 *
 * @author hanansheng
 * @date 2026/02/13
 */
@Data
public class SysPromptKeywordBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 提示词名称
     */
    private String promptKeywordName;

    /**
     * 分析提示词内容
     */
    private String analyzeKeywordContent;

    /**
     * 生成提示词内容
     */
    private String generateKeywordContent;

    /**
     * 分类（对应IndustryEnum的code）
     */
    private String category;

    /**
     * 启用状态
     */
    private String online;
}
