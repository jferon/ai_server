package org.ruoyi.system.domain.bo;

import lombok.Data;

@Data
public class TenantUserAiRightsRecordBo {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 扣减权益类型
     */
    private String deductRightsType;

    /**
     * 创建时间
     */
    private String createTime;

    /**
     * 类型
     */
    private Integer type;

    /**
     * 添加权益类型：1-查询add_chat_count不为空的数据；3-查询add_image_count不为空的数据
     */
    private Integer addCountType;

    /**
     * 备注（对应数据库remark字段）
     */
    private String remark;
}
