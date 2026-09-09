package com.mall.api.payment.vo;

import jakarta.validation.constraints.NotBlank;

/** 微信支付 v3 通知头和原始报文，验签前不得信任 resource 明文。 */
public class WechatNotifyVO {
    @NotBlank private String serialNo;
    @NotBlank private String signature;
    @NotBlank private String timestamp;
    @NotBlank private String nonce;
    @NotBlank private String body;

    public String getSerialNo() { return serialNo; }
    public void setSerialNo(final String serialNo) { this.serialNo = serialNo; }
    public String getSignature() { return signature; }
    public void setSignature(final String signature) { this.signature = signature; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(final String timestamp) { this.timestamp = timestamp; }
    public String getNonce() { return nonce; }
    public void setNonce(final String nonce) { this.nonce = nonce; }
    public String getBody() { return body; }
    public void setBody(final String body) { this.body = body; }
}
