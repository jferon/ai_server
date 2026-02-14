package org.ruoyi.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * 用户权益记录表
 * </p>
 *
 * @author skj, created on 2026-01-31
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Builder(toBuilder = true)
@TableName("tenant_user_ai_rights_record")
@NoArgsConstructor
@AllArgsConstructor
public class TenantUserAiRightsRecord implements Serializable {
    private static final long serialVersionUID = 3670154825218117684L;

    /**
     * 备注: id
     * 是否允许为null: NO
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 备注: 用户id
     */
    private Long userId;

    /**
     * 权益扣减类型
     */
    private Integer deductRightsType;

    /**
     * 备注: 创建时间
     */
    private Date createTime;

    /**
     * 类型 1账号权益下发  2、权益使用扣减  3、权益充值
     */
    private Integer type;

    /**
     * 添加的图片次数-充值和账号下发权益使用
     */
    private Integer addImageCount;

    /**
     * 添加的聊天次数-充值和账号下发权益使用
     */
    private Integer addChatCount;

    /**
     * 添加的视频次数-充值和账号下发权益使用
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

    /**
     * chat_content
     */
    private String chatContent;

}
