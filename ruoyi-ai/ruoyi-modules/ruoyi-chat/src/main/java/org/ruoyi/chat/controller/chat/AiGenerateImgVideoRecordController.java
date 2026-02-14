package org.ruoyi.chat.controller.chat;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import org.ruoyi.common.core.domain.R;
import org.ruoyi.common.satoken.utils.LoginHelper;
import org.ruoyi.common.web.core.BaseController;
import org.ruoyi.service.ISysAiWorkService;
import org.ruoyi.system.domain.bo.AiCharRecordBo;
import org.ruoyi.system.domain.vo.AiChatRecordVo;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 配置信息
 *
 * @author hanansheng
 * @date 2026-01-29
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/chat/record")
public class AiGenerateImgVideoRecordController extends BaseController {

    private final ISysAiWorkService sysAiWorkService;

    /**
     * 查询生成记录列表（不分页）
     *
     * <p>对应表：sys_ai_work</p>
     *
     * @param workType
     */
    @SaIgnore
    @GetMapping("/list")
    public R<List<AiChatRecordVo>> list(@RequestParam(value = "workType", required = false) String workType) {
        if (!LoginHelper.isLogin()) {
            return R.ok(List.of());
        }
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            return R.fail("用户信息获取失败");
        }
        return R.ok(sysAiWorkService.queryList(workType, userId));
    }

    /**
     * 新增生成记录
     *
     * <p>对应表：sys_ai_work</p>
     */
    @SaIgnore
    @PostMapping("/add")
    public R<Long> add(@RequestBody AiCharRecordBo aiCharRecordBo) {
        Long id = sysAiWorkService.insert(aiCharRecordBo);
        if (id == null) {
            return R.fail("新增失败");
        }
        return R.ok(id);
    }

    /**
     * 修改生成记录（基于 id）
     *
     * <p>对应表：sys_ai_work</p>
     */
    @SaIgnore
    @PutMapping("/edit")
    public R<Void> edit(@RequestBody AiCharRecordBo aiCharRecordBo) {
        if (aiCharRecordBo == null || aiCharRecordBo.getId() == null) {
            return R.fail("id不能为空");
        }
        return toAjax(sysAiWorkService.updateById(aiCharRecordBo));
    }

    /**
     * 删除生成记录（批量，基于 id）
     *
     * <p>对应表：sys_ai_work</p>
     */
    @SaIgnore
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        if (ids == null || ids.length == 0) {
            return R.fail("ids不能为空");
        }
        return toAjax(sysAiWorkService.deleteByIds(List.of(ids)));
    }

    /**
     * 根据主键查询生成记录详情
     *
     * <p>对应表：sys_ai_work，主键：work_id</p>
     */
    @SaIgnore
    @GetMapping("/{id}")
    public R<AiChatRecordVo> getInfo(@PathVariable("id") Long id) {
        if (id == null) {
            return R.fail("id不能为空");
        }
        AiChatRecordVo vo = sysAiWorkService.queryById(id);
        if (vo == null) {
            return R.fail("记录不存在");
        }
        return R.ok(vo);
    }

}
