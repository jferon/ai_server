package org.ruoyi.system.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.system.domain.TenantUserAiRights;
import org.ruoyi.system.mapper.TenantUserAiRightsMapper;
import org.ruoyi.system.service.TenantUserRightsService;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Slf4j
@Service
public class TenantUserRightsServiceImpl implements TenantUserRightsService {

    private final TenantUserAiRightsMapper tenantUserAiRightsMapper;

    /**
     * 判断当前用户信息有没有权益
     * userId
     * type 1.对话 2.视频 3.照片
     */
    @Override
    public boolean isUserRights(Long userId,Integer type) {
        TenantUserAiRights tenantUserAiRights = tenantUserAiRightsMapper.selectOne(
                new QueryWrapper<TenantUserAiRights>()
                        .eq(TenantUserAiRights.USER_ID, userId).last("limit 1")
        );
        if (tenantUserAiRights != null) {
            if (type == 1) {
                if (tenantUserAiRights.getChatRights() != 0){
                    return true;
                }
            }else if (type == 2) {
                if (tenantUserAiRights.getImgRights() != 0){
                    return true;
                }
            }else if (type == 3) {
                if (tenantUserAiRights.getVideoRights() != 0){
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 权益使用过后扣除
     * userId
     * type 1.对话 2.视频 3.照片
     */
    @Override
    public void rightsDeduct(Long userId,Integer type){
        TenantUserAiRights tenantUserAiRights = tenantUserAiRightsMapper.selectOne(
                new QueryWrapper<TenantUserAiRights>()
                        .eq(TenantUserAiRights.USER_ID, userId).last("limit 1")
        );
        if (tenantUserAiRights != null) {
            if (type == 1) {
                //99999等于无限
                if (tenantUserAiRights.getChatRights() != 0
                        && tenantUserAiRights.getChatRights() != 99999){
                    tenantUserAiRights.setChatRights(tenantUserAiRights.getChatRights()-1);
                }
            }else if (type == 2) {
                if (tenantUserAiRights.getImgRights() != 0){
                    tenantUserAiRights.setImgRights(tenantUserAiRights.getImgRights()-1);
                }
            }else if (type == 3) {
                if (tenantUserAiRights.getVideoRights() != 0){
                    tenantUserAiRights.setVideoRights(tenantUserAiRights.getVideoRights()-1);
                }
            }
        }
        tenantUserAiRightsMapper.updateById(tenantUserAiRights);
    }
}
