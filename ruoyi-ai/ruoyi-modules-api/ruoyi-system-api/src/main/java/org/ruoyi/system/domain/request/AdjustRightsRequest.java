package org.ruoyi.system.domain.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 调整权益次数请求
 */
@Data
public class AdjustRightsRequest {

    /**
     * 用户ID
     */
    @NotNull(message = "userId不能为空")
    private String userId;

    /**
     * 图片权益次数
     */
    private Integer imgRightsCount;

    /**
     * 对话权益次数
     */
    private Integer chatRightsCount;

    /**
     * 操作类型：1-添加，2-减少
     */
    @NotNull(message = "type不能为空")
    private Integer type;

}
