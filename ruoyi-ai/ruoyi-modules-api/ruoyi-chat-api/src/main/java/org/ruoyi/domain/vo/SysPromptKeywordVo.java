package org.ruoyi.domain.vo;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.ruoyi.domain.SysPromptKeyword;

import java.io.Serial;
import java.io.Serializable;

/**
 * 提示词关键词视图对象 sys_prompt_keyword
 *
 * @author hanansheng
 * @date 2026/02/13
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = SysPromptKeyword.class)
public class SysPromptKeywordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ExcelProperty(value = "主键")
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
     * 分类名称
     */
    private String categoryName;

    /**
     * 启用状态
     */
    private String online;
}
