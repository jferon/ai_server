package org.ruoyi.chat.controller.chat;

import cn.dev33.satoken.annotation.SaIgnore;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import lombok.RequiredArgsConstructor;
import org.ruoyi.common.core.domain.R;
import org.ruoyi.common.core.utils.StringUtils;
import org.ruoyi.common.satoken.utils.LoginHelper;
import org.ruoyi.common.web.core.BaseController;
import org.ruoyi.domain.bo.PromptTemplateBo;
import org.ruoyi.domain.vo.PromptTemplateVo;
import org.ruoyi.service.IPromptTemplateService;
import org.ruoyi.system.domain.bo.SysDictDataBo;
import org.ruoyi.system.service.ISysDictDataService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 智能体创建
 *
 * @author wyj
 * @date 2026-01-29
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/agent")
public class AgentTemplateController extends BaseController {

    private final IPromptTemplateService promptTemplateService;
    private final ISysDictDataService dictDataService;

    /**
     * 张珞用户id，目前只有张珞账号可以新建多个智能体，
     */
    private static final Long USER_ID = 2018879684360278018L;

    /**
     * 返回智能体列表
     */
    @GetMapping("/list")
    public R<List<PromptTemplateVo>> list(@RequestParam(required = false) String promptType) {
        PromptTemplateBo bo = new PromptTemplateBo();
        bo.setPromptType(promptType);
        // 获取当前登录用户ID，查询 user_id 为空或等于当前用户的数据
        if (LoginHelper.isLogin()) {
            bo.setCurrentUserId(LoginHelper.getUserId());
        }
        List<PromptTemplateVo> queryList = promptTemplateService.queryList(bo);
        if (CollectionUtils.isNotEmpty(queryList)) {
            for (PromptTemplateVo promptTemplateVo : queryList) {
                String category = promptTemplateVo.getCategory();
                promptTemplateVo.setType(Integer.parseInt(category.substring(2)));
            }
        }

        // 5表示官方智能体，官方智能体需要排序
        if (StringUtils.isEmpty(promptType) || "5".equals(promptType)) {
            // 定义排序
            Map<Long, Integer> priorityMap = new HashMap<>();
            // ID=109的排第1；ID=14的排第2；ID=102的排第3；ID=4的排第4；ID=35的排第5；ID=3的排第6；ID=2的排第7；ID=1的排第8；ID=5的排第9；
            priorityMap.put(109L, 1);
            priorityMap.put(14L, 2);
            priorityMap.put(102L, 3);
            priorityMap.put(4L, 4);
            priorityMap.put(35L, 5);
            priorityMap.put(3L, 6);
            priorityMap.put(2L, 7);
            priorityMap.put(1L, 8);
            priorityMap.put(5L, 9);

            // 3. 自定义排序逻辑
            Collections.sort(queryList, (item1, item2) -> {
                // 获取两个元素的优先级（未指定的默认给一个大数，排后面）
                int p1 = priorityMap.getOrDefault(item1.getId(), Integer.MAX_VALUE);
                int p2 = priorityMap.getOrDefault(item2.getId(), Integer.MAX_VALUE);

                // 按优先级升序排列（数值小的排前面）
                return Integer.compare(p1, p2);
            });
        }
        return R.ok(queryList);
    }

    /**
     * 新增生成记录
     */
    @PostMapping("/add")
    public R<Void> add(@RequestBody PromptTemplateBo templateBo) {
        // 获取当前登录用户ID
        Long currentUserId = LoginHelper.getUserId();
        // 如果不是特定用户，检查该用户创建的智能体数量
        if (currentUserId != 2018879684360278018L) {
            Long count = promptTemplateService.countByUserId(currentUserId);
            if (count != null && count >= 2) {
                return R.fail("每个用户最多只能创建2个智能体");
            }
        }

        // 新增字典，然后新增提示词模版
        // 查询最新的"智能体%"字典数据（按创建时间倒序取最新一条）
        String latestAgentDictValue = dictDataService.queryLatestAgentDictValue();
        // 若未传 category，则兜底使用字典的 dictValue（如 AI100/AI101...）
        if (StringUtils.isEmpty(latestAgentDictValue)) {
            latestAgentDictValue = "AI1";
        }
        Integer latestNumber = Integer.parseInt(latestAgentDictValue.substring(2));
        SysDictDataBo dictDataBo = new SysDictDataBo();
        dictDataBo.setDictValue("AI" + (latestNumber + 1));
        dictDataBo.setDictLabel("智能体" + (latestNumber + 1));
        dictDataBo.setDictType("prompt_template_type");
        dictDataBo.setDictSort(latestNumber + 1);
        dictDataService.insertDictData(dictDataBo);

        templateBo.setCategory("AI" + (latestNumber + 1));
        if (currentUserId != 2018879684360278018L) {
            templateBo.setUserId(currentUserId);
        }
        return toAjax(promptTemplateService.insertByBo(templateBo));
    }

    /**
     * 修改生成记录
     */
    @PutMapping("/edit")
    public R<Void> edit(@RequestBody PromptTemplateBo templateBo) {
        return toAjax(promptTemplateService.updateByBo(templateBo));
    }

    /**
     * 删除生成记录
     */
    @DeleteMapping("/delete/{id}")
    public R<Void> remove(@PathVariable Long id) {
        if (id == null) {
            return R.fail("id不能为空");
        }
        if (promptTemplateService.deleteById(id)) {
            return toAjax(true);
        }
        return R.fail("id对应的数据不存在");
    }

    /**
     * 根据主键查询
     */
    @GetMapping("/query/{id}")
    public R<PromptTemplateVo> getInfo(@PathVariable("id") Long id) {
        if (id == null) {
            return R.fail("id不能为空");
        }
        PromptTemplateVo promptTemplateVo = promptTemplateService.queryById(id);
        if (promptTemplateVo == null) {
            return R.fail("记录不存在");
        }
        return R.ok(promptTemplateVo);
    }
}
