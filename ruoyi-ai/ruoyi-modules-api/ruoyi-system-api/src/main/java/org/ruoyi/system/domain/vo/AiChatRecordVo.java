package org.ruoyi.system.domain.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Date;

/**
 * AI生成记录查询
 *
 * @author hanansheng
 */
@Data
public class AiChatRecordVo {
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
    @JsonIgnore
    private Date createTime;

    /**
     * 创建时间（yyyy-MM-dd HH:mm:ss）
     */
    @JsonProperty("createTime")
    private String createTimeText;

    /**
     * 更新者
     */
    private String updateBy;

    /**
     * 更新时间
     */
    @JsonIgnore
    private Date updateTime;

    /**
     * 更新时间（yyyy-MM-dd HH:mm:ss）
     */
    @JsonProperty("updateTime")
    private String updateTimeText;
}
