package org.ruoyi.chat.controller.chat;

import cn.dev33.satoken.annotation.SaIgnore;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.ruoyi.chat.enums.IndustryEnum;
import org.ruoyi.common.core.domain.R;
import org.ruoyi.common.core.validate.EditGroup;
import org.ruoyi.common.web.core.BaseController;
import org.ruoyi.core.page.PageQuery;
import org.ruoyi.core.page.TableDataInfo;
import org.ruoyi.domain.bo.SysPromptKeywordBo;
import org.ruoyi.domain.vo.SysPromptKeywordVo;
import org.ruoyi.service.ISysPromptKeywordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * 提示词管理
 * @author hanansheng
 * @date 2026/02/13
 */
@Api(tags = "提示词管理")
@RequiredArgsConstructor
@RestController
@RequestMapping("/prompt/manage")
public class PromptKeywordController extends BaseController {

    private final ISysPromptKeywordService sysPromptKeywordService;

    /**
     * 根据行业分类查询提示词关键词（只返回一条记录）
     *
     * @param category 行业分类code（对应IndustryEnum的code）
     * @return 提示词关键词
     */
    @SaIgnore
    @ApiOperation("根据行业分类查询提示词关键词")
    @GetMapping("/keywords/{category}")
    public R<SysPromptKeywordVo> listByCategory(
            @ApiParam(value = "行业分类code", required = true) @PathVariable Integer category) {
        if (category == null){
            return R.fail("行业类目不允许为空");
        }
        // 校验category是否为有效的IndustryEnum code
        IndustryEnum industryEnum = IndustryEnum.getByCode(category);
        if (industryEnum == null) {
            return R.fail("无效的行业分类code: " + category);
        }
        SysPromptKeywordVo vo = sysPromptKeywordService.queryByCategory(String.valueOf(category));
        return R.ok(vo);
    }

    /**
     * 分页查询提示词关键词列表
     */
    @ApiOperation("分页查询提示词关键词列表")
    @GetMapping("/list")
    public TableDataInfo<SysPromptKeywordVo> list(SysPromptKeywordBo bo, PageQuery pageQuery) {
        TableDataInfo<SysPromptKeywordVo> pageData = sysPromptKeywordService.queryPageList(bo, pageQuery);
        // 将category映射为IndustryEnum的name
        Optional.ofNullable(pageData.getRows()).ifPresent(rows -> rows.forEach(vo ->
            Optional.ofNullable(vo.getCategory())
                .map(Integer::valueOf)
                .map(IndustryEnum::getByCode)
                .map(IndustryEnum::getName)
                .ifPresent(vo::setCategoryName)
        ));
        return pageData;
    }

    /**
     * 根据主键修改分析提示词内容、生成提示词内容、启用状态
     */
    @ApiOperation("修改提示词关键词内容")
    @PutMapping("/update")
    public R<Void> update(@Validated(EditGroup.class) @RequestBody SysPromptKeywordBo bo) {
        return toAjax(sysPromptKeywordService.updateKeywordContent(bo));
    }
}
