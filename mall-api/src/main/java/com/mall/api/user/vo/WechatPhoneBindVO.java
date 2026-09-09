package com.mall.api.user.vo;

import jakarta.validation.constraints.NotBlank;

/** 微信手机号动态令牌，不保存原始 code。 */
public class WechatPhoneBindVO {

    @NotBlank(message = "微信手机号code不能为空")
    private String code;

    public String getCode() {
        return code;
    }

    public void setCode(final String code) {
        this.code = code;
    }
}
