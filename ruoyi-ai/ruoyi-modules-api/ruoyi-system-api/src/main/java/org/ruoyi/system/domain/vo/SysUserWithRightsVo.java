package org.ruoyi.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 用户信息及权益视图对象
 *
 * @author ruoyi
 */
@Data
public class SysUserWithRightsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户账号
     */
    private String userName;

    /**
     * 头像地址
     */
    private String avatar;

    /**
     * 状态
     */
    private String status;

    /**
     * 手机号码
     */
    private String phonenumber;

    /**
     * 用户昵称
     */
    private String nickName;

    /**
     * 创建时间
     */
    private Date createTime;

    // ========== 权益信息 ==========

    /**
     * 图片权益剩余次数
     */
    private Integer imgRights;

    /**
     * 视频权益剩余次数
     */
    private Integer videoRights;

    /**
     * 对话权益剩余次数
     */
    private Integer chatRights;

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

    /**
     * 图片已使用次数
     */
    private Integer alreadyUseImgCount;

    /**
     * 视频已使用次数
     */
    private Integer alreadyUseVideoCount;

    /**
     * 对话已使用次数
     */
    private Integer alreadyUseChatCount;

    /**
     * 权益创建时间
     */
    private Date rightsCreateTime;

    /**
     * 权益更新时间
     */
    private Date rightsUpdateTime;
}
