package org.ruoyi.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;

/**
 * AI生成记录 sys_ai_work
 *
 * @author hanansheng
 * @date 2026-01-29
 */
@Data
@EqualsAndHashCode()
@TableName("sys_ai_work")
public class AiChatRecord {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "work_id")
    private Long workId;

    /**
     * 用户id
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
     * oss地址
     */
    private String fileUrl;

    /**
     * 缩略图地址
     */
    private String thumbnailUrl;

    /**
     * 提示词
     */
    private String promptText;

    /**
     * 状态
     */
    private String status;

    /**
     * 删除标志
     */
    private String delFlag;

    /**
     * 创建者
     */
    private String createBy;

    /**
     * 更新者
     */
    private String updateBy;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;
}
