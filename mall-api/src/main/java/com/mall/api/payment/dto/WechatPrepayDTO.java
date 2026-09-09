package com.mall.api.payment.dto;

import java.math.BigDecimal;

/** 返回给小程序 wx.requestPayment 的参数，不包含商户私钥。 */
public class WechatPrepayDTO {
    private String payNo;
    private String prepayId;
    private String appId;
    private String timeStamp;
    private String nonceStr;
    private String packageValue;
    private String signType;
    private String paySign;
    private BigDecimal payAmount;
    private String channelMode;

    public String getPayNo() { return payNo; }
    public void setPayNo(final String payNo) { this.payNo = payNo; }
    public String getPrepayId() { return prepayId; }
    public void setPrepayId(final String prepayId) { this.prepayId = prepayId; }
    public String getAppId() { return appId; }
    public void setAppId(final String appId) { this.appId = appId; }
    public String getTimeStamp() { return timeStamp; }
    public void setTimeStamp(final String timeStamp) { this.timeStamp = timeStamp; }
    public String getNonceStr() { return nonceStr; }
    public void setNonceStr(final String nonceStr) { this.nonceStr = nonceStr; }
    public String getPackageValue() { return packageValue; }
    public void setPackageValue(final String packageValue) { this.packageValue = packageValue; }
    public String getSignType() { return signType; }
    public void setSignType(final String signType) { this.signType = signType; }
    public String getPaySign() { return paySign; }
    public void setPaySign(final String paySign) { this.paySign = paySign; }
    public BigDecimal getPayAmount() { return payAmount; }
    public void setPayAmount(final BigDecimal payAmount) { this.payAmount = payAmount; }
    public String getChannelMode() { return channelMode; }
    public void setChannelMode(final String channelMode) { this.channelMode = channelMode; }
}
