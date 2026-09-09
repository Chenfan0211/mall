package com.mall.api.auth.vo;

import jakarta.validation.constraints.NotBlank;

public class RefreshTokenVO {

    @NotBlank(message = "刷新令牌不能为空")
    private String refreshToken;

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(final String refreshToken) { this.refreshToken = refreshToken; }
}
