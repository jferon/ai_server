package org.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.ruoyi.system.domain.TenantUserAiRightsRecord;

/**
 * 用户权益扣减记录表 Mapper 接口
 *
 * <p>对应表：tenant_user_ai_rights_deduct_record</p>
 */
@Mapper
public interface TenantUserAiRightsRecordMapper extends BaseMapper<TenantUserAiRightsRecord> {
}

