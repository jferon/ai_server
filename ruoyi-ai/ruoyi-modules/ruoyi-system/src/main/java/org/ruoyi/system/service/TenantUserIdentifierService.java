package org.ruoyi.system.service;

import org.ruoyi.system.domain.TenantUserIdentifier;
import org.ruoyi.system.domain.vo.InviteInfoVo;
import org.ruoyi.system.domain.vo.UserIdentifierInfoVo;

import java.util.List;

/**
 * 用户唯一标识服务接口
 *
 * @author ruoyi
 */
public interface TenantUserIdentifierService {

    /**
     * 获取用户标识信息
     *
     * @param userId 用户ID
     * @return 用户标识信息VO
     */
    UserIdentifierInfoVo getIdentifierInfo(Long userId);

    /**
     * 根据用户ID查询identifier
     *
     * @param userId 用户ID
     * @return identifier
     */
    String selectIdentifierByUserId(Long userId);

    /**
     * 统计parent_user_id等于指定用户ID的记录总数
     *
     * @param parentUserId 父级用户ID
     * @return 记录总数
     */
    Long countByParentUserId(Long parentUserId);

    /**
     * 插入用户标识信息
     *
     * @param tenantUserIdentifier 用户标识信息
     * @return 插入结果
     */
    int insertIdentifierInfo(TenantUserIdentifier tenantUserIdentifier);

    /**
     * 获取用户邀请信息
     *
     * @param userId 用户ID
     * @return 邀请信息VO列表
     */
    List<InviteInfoVo> getInviteInfo(Long userId);
}
