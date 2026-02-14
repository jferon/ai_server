package org.ruoyi.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.*;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * 用户唯一标识库
 * </p>
 *
 * @author skj, created on 2026-01-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class TenantUserIdentifier implements Serializable {

    private static final long serialVersionUID = -3692533930401629514L;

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
     * 备注: 1.推广
     * 是否允许为null: YES
     */
    private Integer type;

    /**
     * 备注: 唯一标识
     * 是否允许为null: YES
     */
    private String identifier;

    /**
     * 备注: 创建时间
     * 是否允许为null: YES
     */
    private Date createTime;

    /**
     * 备注: 父级用户id
     * 是否允许为null: YES
     */
    private Long parentUserId;

    /**
     * 父级邀请码
     */
    private String parentInviteCode;


    public static final String ID = "id";

    public static final String USER_ID = "user_id";

    public static final String TYPE = "type";

    public static final String IDENTIFIER = "identifier";

    public static final String CREATE_TIME = "create_time";

    public static final String PARENT_USER_ID = "parent_user_id";

    public static final String PARENT_INVITE_CODE = "parent_invite_code";

}
