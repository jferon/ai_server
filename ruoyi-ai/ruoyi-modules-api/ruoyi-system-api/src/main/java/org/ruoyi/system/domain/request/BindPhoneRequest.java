package org.ruoyi.system.domain.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 绑定/换绑手机号请求
 */
@Data
public class BindPhoneRequest {

    /**
     * 手机号
     */
    @NotBlank(message = "手机号不能为空")
    private String phonenumber;

    /**
     * 短信验证码
     */
    @NotBlank(message = "验证码不能为空")
    private String code;

}
