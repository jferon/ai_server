package org.ruoyi.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * 用户权益关联表
 * </p>
 *
 * @author skj, created on 2026-01-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Builder(toBuilder = true)
@TableName("tenant_user_ai_rights")
@NoArgsConstructor
@AllArgsConstructor
public class TenantUserAiRights implements Serializable {

    private static final long serialVersionUID = 3670154825218117684L;

    /**
     * 备注: id
     * 是否允许为null: NO
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 备注: 用户id
     * 是否允许为null: YES
     */
    private Long userId;

    /**
     * 备注: 图片权益次数
     * 是否允许为null: YES
     */
    private Integer imgRights;

    /**
     * 备注: 视频权益次数
     * 是否允许为null: YES
     */
    private Integer videoRights;

    /**
     * 备注: 对话权益次数（99999的话视为无限制）
     * 是否允许为null: YES
     */
    private Integer chatRights;

    /**
     * 备注: 创建时间
     * 是否允许为null: YES
     */
    private Date createTime;

    /**
     * 备注: 创建时间
     * 是否允许为null: YES
     */
    private Date updateTime;

    /**
     * 图片次数已使用次数
     */
    private Integer alreadyUseImgCount;

    /**
     * 视频次数已使用次数
     */
    private Integer alreadyUseVideoCount;

    /**
     * 对话次数已使用次数
     */
    private Integer alreadyUseChatCount;

    /**
     * 图片总次数
     */
    private Integer totalImgCount;

    /**
     * 视频总次数
     */
    private Integer totalVideoCount;

    /**
     * 对话总次数
     */
    private Integer totalChatCount;



    public static final String ID = "id";

    public static final String USER_ID = "user_id";

    public static final String IMG_RIGHTS = "img_rights";

    public static final String VIDEO_RIGHTS = "video_rights";

    public static final String CHAT_RIGHTS = "chat_rights";

    public static final String CREATE_TIME = "create_time";

    public static final String UPDATE_TIME = "update_time";

    public static final String ALREADY_USE_IMG_RIGHTS = "already_use_img_rights";

    public static final String ALREADY_USE_VIDEO_RIGHTS = "already_use_video_rights";

    public static final String ALREADY_USE_CHAT_RIGHTS = "already_use_chat_rights";

}
