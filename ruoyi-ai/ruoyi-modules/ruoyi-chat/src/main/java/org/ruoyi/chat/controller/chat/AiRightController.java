package org.ruoyi.chat.controller.chat;

import cn.dev33.satoken.annotation.SaIgnore;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.ruoyi.chat.enums.AiSceneType;
import org.ruoyi.chat.service.chat.IAiRightService;
import org.ruoyi.common.core.domain.R;
import org.ruoyi.common.web.core.BaseController;
import org.ruoyi.system.domain.bo.TenantUserAiRightsBo;
import org.ruoyi.system.domain.bo.TenantUserAiRightsRecordBo;
import org.ruoyi.system.domain.request.AdjustRightsRequest;
import org.ruoyi.system.domain.vo.TenantUserAiRightsRecordVo;
import org.ruoyi.system.domain.vo.TenantUserAiRightsVo;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 配置信息
 *
 * @author hanansheng
 * @date 2026-02-03
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/ai/rights")
public class AiRightController extends BaseController {

    private final IAiRightService aiRightService;

    /**
     * 根据用户ID查询用户权益
     *
     * <p>对应表：tenant_user_ai_rights</p>
     *
     * @param userId 用户ID
     */
    @GetMapping("/query/{userId}")
    public R<TenantUserAiRightsVo> getByUserId(@NotNull(message = "userId不能为空") @PathVariable Long userId) {
        TenantUserAiRightsBo bo = new TenantUserAiRightsBo();
        bo.setUserId(userId);
        TenantUserAiRightsVo rights = aiRightService.queryByUserId(bo);
        if (rights == null) {
            return R.fail("权益信息不存在");
        }
        return R.ok(rights);
    }

    /**
     * 根据用户ID查询用户权益记录
     *
     * <p>对应表：tenant_user_ai_rights_record</p>
     *
     * @param userId     用户ID
     * @param promptType 场景类型（非必传，对应remark字段）
     */
    @GetMapping("/record/query/{userId}")
    public R<List<TenantUserAiRightsRecordVo>> getRecordByUserId(
        @NotNull(message = "userId不能为空") @PathVariable Long userId,
        String promptType
    ) {
        TenantUserAiRightsRecordBo bo = new TenantUserAiRightsRecordBo();
        bo.setUserId(userId);
        bo.setRemark(promptType);
        List<TenantUserAiRightsRecordVo> list = aiRightService.queryRecordListByUserId(bo);
        // remark 字段存的是场景 code（workType），对外返回时映射为 AiSceneType 的 name
        if (list != null && !list.isEmpty()) {
            list.forEach(vo -> {
                String code = vo.getRemark();
                if (!StringUtils.hasText(code)) {
                    return;
                }
                try {
                    vo.setRemark(AiSceneType.fromCode(code).getName());
                } catch (Exception ignored) {
                    // code 非 AiSceneType（或已是中文），保持原样返回，避免接口报错
                }
            });
        }
        return R.ok(list);
    }

    /**
     * 查询权益使用记录
     *
     * @param userId       用户ID
     * @param type         类型
     * @param addCountType 添加权益类型：1-查询add_chat_count不为空的数据；3-查询add_image_count不为空的数据
     */
    @GetMapping("/record/usage")
    public R<List<TenantUserAiRightsRecordVo>> queryRightsUsageRecord(
        @NotNull(message = "userId不能为空") Long userId,
        Integer type,
        Integer addCountType
    ) {
        TenantUserAiRightsRecordBo bo = new TenantUserAiRightsRecordBo();
        bo.setUserId(userId);
        bo.setType(type);
        bo.setAddCountType(addCountType);
        List<TenantUserAiRightsRecordVo> list = aiRightService.queryRightsUsageRecord(bo);
        return R.ok(list);
    }

    /**
     * 调整权益次数（添加或减少）
     *
     * <p>对应表：tenant_user_ai_rights、tenant_user_ai_rights_record</p>
     *
     * @param request 请求参数，包含userId、imgRightsCount、chatRightsCount、type
     *                type=1：添加权益
     *                type=2：减少权益
     */
    @PostMapping("/adjust")
    public R<Void> adjustRights(@Validated @RequestBody AdjustRightsRequest request) {
        aiRightService.adjustRights(request);
        return R.ok();
    }


}
