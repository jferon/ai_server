package org.ruoyi.chat.service.chat;

import org.ruoyi.system.domain.bo.TenantUserAiRightsBo;
import org.ruoyi.system.domain.bo.TenantUserAiRightsRecordBo;
import org.ruoyi.system.domain.request.AdjustRightsRequest;
import org.ruoyi.system.domain.vo.TenantUserAiRightsRecordVo;
import org.ruoyi.system.domain.vo.TenantUserAiRightsVo;

import java.util.List;

/**
 * AI 权益服务
 */
public interface IAiRightService {

    /**
     * 根据用户ID查询权益信息
     *
     * @param bo 查询参数
     * @return 权益信息（不存在则返回 null）
     */
    TenantUserAiRightsVo queryByUserId(TenantUserAiRightsBo bo);

    /**
     * 根据用户ID查询权益变更记录列表
     *
     * <p>对应表：tenant_user_ai_rights_record</p>
     *
     * @param bo 查询参数
     * @return 记录列表（为空则返回空集合）
     */
    List<TenantUserAiRightsRecordVo> queryRecordListByUserId(TenantUserAiRightsRecordBo bo);

    /**
     * 扣减图片权益次数，并记录到 tenant_user_ai_rights_record
     *
     * @param userId 用户ID
     * @param count  本次扣减次数（>0）
     */
    void deductImageRights(Long userId, int count, String workType);

    /**
     * 检查用户是否拥有足够的对话权益
     *
     * @param userId        用户ID
     * @param requiredCount 所需扣除的次数
     * @return 是否拥有足够权益
     */
    boolean hasSufficientChatRights(Long userId, int requiredCount);

    /**
     * 扣减对话权益次数，并记录到 tenant_user_ai_rights_record
     *
     * @param userId 用户ID
     * @param count  本次扣减次数（>0）
     * @param remark 备注
     */
    void deductChatRights(Long userId, int count, String remark, String content);

    /**
     * 灵活扣减对话权益次数（若权益不足则扣减至0），并记录到 tenant_user_ai_rights_record
     *
     * @param userId 用户ID
     * @param count  期望扣减次数（>0）
     * @param remark 备注
     * @return 实际扣减的次数
     */
    int deductChatRightsFlexible(Long userId, int count, String remark, String content);

    /**
     * 查询权益使用记录
     *
     * @param bo 查询参数，包含userId、type、addCountType
     *           addCountType=1：查询add_chat_count不为空的数据
     *           addCountType=3：查询add_image_count不为空的数据
     * @return 记录列表
     */
    List<TenantUserAiRightsRecordVo> queryRightsUsageRecord(TenantUserAiRightsRecordBo bo);

    /**
     * 调整权益次数（添加或减少）
     *
     * @param request 请求参数，包含userId、imgRightsCount、chatRightsCount、type
     *                type=1：添加权益（img_rights/chat_rights和total_img_count/total_chat_count增加）
     *                type=2：减少权益（img_rights/chat_rights和total_img_count/total_chat_count减少）
     */
    void adjustRights(AdjustRightsRequest request);
}

