package org.ruoyi.system.service;

public interface TenantUserRightsService {
     boolean isUserRights(Long userId,Integer type);
    void rightsDeduct(Long userId,Integer type);
}
