package org.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.ruoyi.system.domain.TenantUserIdentifier;

import java.util.List;

/**
 * <p>
 * 用户唯一标识库 Mapper 接口
 * </p>
 *
 * @author skj, created on 2026-01-24
 */
@Mapper
public interface TenantUserIdentifierMapper extends BaseMapper<TenantUserIdentifier> {

    /**
     * 根据用户ID查询identifier
     *
     * @param userId 用户ID
     * @return identifier
     */
    String selectIdentifierByUserId(@Param("userId") Long userId);

    /**
     * 统计parent_user_id等于指定用户ID的记录总数
     *
     * @param parentUserId 父级用户ID
     * @return 记录总数
     */
    Long countByParentUserId(@Param("parentUserId") Long parentUserId);

    /**
     * 统计parent_invite_code等于指定identifier的记录总数
     *
     * @param parentInviteCode 父级邀请码（即用户的identifier）
     * @return 记录总数
     */
    Long countByParentInviteCode(@Param("parentInviteCode") String parentInviteCode);


    /**
     * 查询用户邀请信息
     *
     * @param parentInviteCode
     */
    List<TenantUserIdentifier> selectInviteInfo(@Param("parentInviteCode") String parentInviteCode);
}
