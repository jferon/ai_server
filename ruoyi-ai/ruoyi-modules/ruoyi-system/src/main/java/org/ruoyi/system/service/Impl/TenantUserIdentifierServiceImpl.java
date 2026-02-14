package org.ruoyi.system.service.Impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.ruoyi.system.domain.TenantUserIdentifier;
import org.ruoyi.system.domain.vo.InviteInfoVo;
import org.ruoyi.system.domain.vo.SysUserVo;
import org.ruoyi.system.domain.vo.UserIdentifierInfoVo;
import org.ruoyi.system.mapper.TenantUserIdentifierMapper;
import org.ruoyi.system.service.ISysUserService;
import org.ruoyi.system.service.TenantUserIdentifierService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户唯一标识服务实现类
 *
 * @author ruoyi
 */
@RequiredArgsConstructor
@Slf4j
@Service
public class TenantUserIdentifierServiceImpl implements TenantUserIdentifierService {

    private final TenantUserIdentifierMapper tenantUserIdentifierMapper;
    private final ISysUserService userService;


    /**
     * 获取用户标识信息
     *
     * @param userId 用户ID
     * @return 用户标识信息VO
     */
    @Override
    public UserIdentifierInfoVo getIdentifierInfo(Long userId) {
        UserIdentifierInfoVo vo = new UserIdentifierInfoVo();
        // 查询当前用户的identifier
        String identifier = tenantUserIdentifierMapper.selectIdentifierByUserId(userId);
        vo.setInviteUrl("https://www.youtaojinai.com/chatAi/chat?inviteUrl=" + identifier);
        // 根据identifier统计parent_invite_code等于该identifier的记录总数
        Long childUserCount = tenantUserIdentifierMapper.countByParentInviteCode(identifier);
        vo.setChildUserCount(childUserCount);
        return vo;
    }

    /**
     * 根据用户ID查询identifier
     *
     * @param userId 用户ID
     * @return identifier
     */
    @Override
    public String selectIdentifierByUserId(Long userId) {
        return tenantUserIdentifierMapper.selectIdentifierByUserId(userId);
    }

    /**
     * 统计parent_user_id等于指定用户ID的记录总数
     *
     * @param parentUserId 父级用户ID
     * @return 记录总数
     */
    @Override
    public Long countByParentUserId(Long parentUserId) {
        return tenantUserIdentifierMapper.countByParentUserId(parentUserId);
    }

    @Override
    public int insertIdentifierInfo(TenantUserIdentifier tenantUserIdentifier) {
        return tenantUserIdentifierMapper.insert(tenantUserIdentifier);
    }

    @Override
    public List<InviteInfoVo> getInviteInfo(Long userId) {
        String inviteCode = tenantUserIdentifierMapper.selectIdentifierByUserId(userId);
        if (StringUtils.isBlank(inviteCode)) {
            return Lists.newArrayList();
        }
        List<TenantUserIdentifier> tenantUserIdentifiers = tenantUserIdentifierMapper.selectInviteInfo(inviteCode);
        if (CollectionUtils.isEmpty(tenantUserIdentifiers)) {
            return Lists.newArrayList();
        }
        List<Long> userIdList = tenantUserIdentifiers.stream().map(TenantUserIdentifier::getUserId).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(userIdList)) {
            return Lists.newArrayList();
        }

        // 根据用户id查询用户信息
        List<SysUserVo> userList = userService.selectUserListByIdList(userIdList);
        if (CollectionUtils.isEmpty(userList)) {
            return Lists.newArrayList();
        }
        List<InviteInfoVo> inviteInfoVoList = new ArrayList<>();
        for (SysUserVo sysUserVo : userList) {
            InviteInfoVo inviteInfoVo = new InviteInfoVo();
            inviteInfoVo.setUserName(sysUserVo.getUserName());
            inviteInfoVo.setPhoneNumber(sysUserVo.getPhonenumber());
            inviteInfoVoList.add(inviteInfoVo);
        }
        return inviteInfoVoList;
    }
}
