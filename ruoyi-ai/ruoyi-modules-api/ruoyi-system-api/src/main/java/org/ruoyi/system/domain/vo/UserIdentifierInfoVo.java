package org.ruoyi.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户标识信息VO
 *
 * @author ruoyi
 */
@Data
public class UserIdentifierInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户邀请地址
     */
    private String inviteUrl;

    /**
     * 下级用户数量（parent_user_id等于当前用户ID的记录总数）
     */
    private Long childUserCount;

}
