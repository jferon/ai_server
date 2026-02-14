package org.ruoyi.system.domain.bo;

import lombok.Data;

@Data
public class AiCharRecordBo {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 作品类型
     */
    private String workType;

    /**
     * 作品标题
     */
    private String workTitle;

    /**
     * 原图/视频地址url
     */
    private String fileUrl;

    /**
     * 缩略图地址
     */
    private String thumbnailUrl;

    /**
     * AI提示词
     */
    private String promptText;

    /**
     * 状态
     */
    private String status;

    /**
     * 删除状态
     */
    private String delFlag;

    /**
     * 创建者
     */
    private String createBy;

    /**
     * 创建时间
     */
    private String createTime;

    /**
     * 更新者
     */
    private String updateBy;

    /**
     * 更新时间
     */
    private String updateTime;
}
