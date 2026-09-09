package com.mall.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("usr_user")
public class UsrUser extends BaseEntity {
    private String openId;
    private Long status;

    public String getOpenId() { return openId; }
    public void setOpenId(final String openId) { this.openId = openId; }
    public Long getStatus() { return status; }
    public void setStatus(final Long status) { this.status = status; }
}
