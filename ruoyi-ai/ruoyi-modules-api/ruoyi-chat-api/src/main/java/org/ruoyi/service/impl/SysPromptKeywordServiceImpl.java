package org.ruoyi.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.ruoyi.common.core.utils.StringUtils;
import org.ruoyi.core.page.PageQuery;
import org.ruoyi.core.page.TableDataInfo;
import org.ruoyi.domain.SysPromptKeyword;
import org.ruoyi.domain.bo.SysPromptKeywordBo;
import org.ruoyi.domain.vo.SysPromptKeywordVo;
import org.ruoyi.mapper.SysPromptKeywordMapper;
import org.ruoyi.service.ISysPromptKeywordService;
import org.springframework.stereotype.Service;

/**
 * 提示词关键词Service业务层处理
 *
 * @author hanansheng
 * @date 2026/02/13
 */
@Service
@RequiredArgsConstructor
public class SysPromptKeywordServiceImpl implements ISysPromptKeywordService {

    private final SysPromptKeywordMapper baseMapper;

    /**
     * 根据分类查询提示词关键词（只返回一条记录）
     *
     * @param category 分类（对应IndustryEnum的code）
     * @return 提示词关键词
     */
    @Override
    public SysPromptKeywordVo queryByCategory(String category) {
        LambdaQueryWrapper<SysPromptKeyword> lqw = Wrappers.lambdaQuery();
        lqw.eq(SysPromptKeyword::getCategory, category)
           .last("LIMIT 1");
        return baseMapper.selectVoOne(lqw);
    }

    /**
     * 分页查询提示词关键词列表
     */
    @Override
    public TableDataInfo<SysPromptKeywordVo> queryPageList(SysPromptKeywordBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<SysPromptKeyword> lqw = buildQueryWrapper(bo);
        Page<SysPromptKeywordVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(result);
    }

    /**
     * 根据主键修改分析提示词内容、生成提示词内容、启用状态
     */
    @Override
    public Boolean updateKeywordContent(SysPromptKeywordBo bo) {
        LambdaUpdateWrapper<SysPromptKeyword> luw = Wrappers.lambdaUpdate();
        luw.eq(SysPromptKeyword::getId, bo.getId())
           .set(bo.getAnalyzeKeywordContent() != null, SysPromptKeyword::getAnalyzeKeywordContent, bo.getAnalyzeKeywordContent())
           .set(bo.getGenerateKeywordContent() != null, SysPromptKeyword::getGenerateKeywordContent, bo.getGenerateKeywordContent())
           .set(bo.getOnline() != null, SysPromptKeyword::getOnline, bo.getOnline());
        return baseMapper.update(null, luw) > 0;
    }

    private LambdaQueryWrapper<SysPromptKeyword> buildQueryWrapper(SysPromptKeywordBo bo) {
        LambdaQueryWrapper<SysPromptKeyword> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getPromptKeywordName()), SysPromptKeyword::getPromptKeywordName, bo.getPromptKeywordName());
        lqw.eq(StringUtils.isNotBlank(bo.getCategory()), SysPromptKeyword::getCategory, bo.getCategory());
        lqw.eq(StringUtils.isNotBlank(bo.getOnline()), SysPromptKeyword::getOnline, bo.getOnline());
        return lqw;
    }
}
