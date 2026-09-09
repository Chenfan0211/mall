package com.mall.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;
import java.time.LocalDateTime;

@TableName("usr_wechat_identity")
public class WechatIdentity extends BaseEntity {
    private String appId;
    private String openId;
    private String unionId;
    private Long userId;
    private LocalDateTime lastLoginTime;

    public String getAppId() { return appId; }
    public void setAppId(final String appId) { this.appId = appId; }
    public String getOpenId() { return openId; }
    public void setOpenId(final String openId) { this.openId = openId; }
    public String getUnionId() { return unionId; }
    public void setUnionId(final String unionId) { this.unionId = unionId; }
    public Long getUserId() { return userId; }
    public void setUserId(final Long userId) { this.userId = userId; }
    public LocalDateTime getLastLoginTime() { return lastLoginTime; }
    public void setLastLoginTime(final LocalDateTime lastLoginTime) { this.lastLoginTime = lastLoginTime; }
}
