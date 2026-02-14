package org.ruoyi.service;

import org.ruoyi.core.page.PageQuery;
import org.ruoyi.core.page.TableDataInfo;
import org.ruoyi.domain.bo.SysPromptKeywordBo;
import org.ruoyi.domain.vo.SysPromptKeywordVo;

/**
 * 提示词关键词Service接口
 *
 * @author hanansheng
 * @date 2026/02/13
 */
public interface ISysPromptKeywordService {

    /**
     * 根据分类查询提示词关键词（只返回一条记录）
     *
     * @param category 分类（对应IndustryEnum的code）
     * @return 提示词关键词
     */
    SysPromptKeywordVo queryByCategory(String category);

    /**
     * 分页查询提示词关键词列表
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页数据
     */
    TableDataInfo<SysPromptKeywordVo> queryPageList(SysPromptKeywordBo bo, PageQuery pageQuery);

    /**
     * 根据主键修改分析提示词内容、生成提示词内容、启用状态
     *
     * @param bo 修改参数
     * @return 是否成功
     */
    Boolean updateKeywordContent(SysPromptKeywordBo bo);
}
