package com.mall.api.payment.vo;

import jakarta.validation.constraints.NotBlank;

/** 微信小程序预支付请求。订单、用户和 OpenID 均由服务端从路径及认证主体取得。 */
public class WechatPrepayRequestVO {
    @NotBlank(message = "幂等键不能为空")
    private String idempotentKey;

    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
}
