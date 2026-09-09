package com.mall.api.auth.vo;

import jakarta.validation.constraints.NotBlank;

public class WechatLoginVO {
    @NotBlank(message = "微信登录code不能为空")
    private String code;
    @NotBlank(message = "设备幂等键不能为空")
    private String deviceIdempotentKey;
    private String appId;

    public String getCode() { return code; }
    public void setCode(final String code) { this.code = code; }
    public String getAppId() { return appId; }
    public void setAppId(final String appId) { this.appId = appId; }
    public String getDeviceIdempotentKey() { return deviceIdempotentKey; }
    public void setDeviceIdempotentKey(final String deviceIdempotentKey) { this.deviceIdempotentKey = deviceIdempotentKey; }
}
