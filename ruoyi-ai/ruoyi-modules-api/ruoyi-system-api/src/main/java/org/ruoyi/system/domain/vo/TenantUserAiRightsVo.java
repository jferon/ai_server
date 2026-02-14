package org.ruoyi.system.domain.vo;

import lombok.Data;

import java.util.Date;

/**
 * 用户权益视图对象
 */
@Data
public class TenantUserAiRightsVo {

    private Long id;

    private Long userId;

    private Integer imgRights;

    private Integer videoRights;

    private Integer chatRights;

    private Date createTime;

    private Date updateTime;

    private Integer alreadyUseImgCount;

    private Integer alreadyUseVideoCount;

    private Integer alreadyUseChatCount;

    private Integer imgTotalCount;

    private Integer videoTotalCount;

    private Integer chatTotalCount;
}

