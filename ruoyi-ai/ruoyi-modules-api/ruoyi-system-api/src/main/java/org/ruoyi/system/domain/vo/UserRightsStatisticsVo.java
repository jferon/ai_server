package org.ruoyi.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户及权益统计视图对象
 *
 * @author ruoyi
 */
@Data
public class UserRightsStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户总数
     */
    private Long totalUserCount;

    /**
     * 图片权益总数（所有用户 total_img_count 的总和）
     */
    private Long totalImgCountSum;

    /**
     * 对话权益总数（所有用户 total_chat_count 的总和）
     */
    private Long totalChatCountSum;
}
