package org.ruoyi.system.domain.vo;

import lombok.Data;

import java.util.Date;

/**
 * 用户权益扣减记录
 *
 * @author hanansheng
 */
@Data
public class TenantUserAiRightsRecordVo {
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
    private Integer deductRightsType;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 类型
     */
    private Integer type;

    /**
     * 添加的图片数量
     */
    private Integer addImageCount;

    /**
     * 添加的聊天数量
     */
    private Integer addChatCount;

    /**
     * 添加的视频数量
     */
    private Integer addVideoCount;

    /**
     * 扣减的数量
     */
    private Integer deductCount;

    /**
     * 备注
     */
    private String remark;
}
