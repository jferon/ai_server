package org.ruoyi.system.domain.vo;

import lombok.Data;

import java.io.Serial;

@Data
public class InviteInfoVo {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户手机号
     */
    private String phoneNumber;

    /**
     * 用户登录名
     */
    private String userName;
}
