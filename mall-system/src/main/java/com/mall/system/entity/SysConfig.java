package com.mall.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("sys_config")
public class SysConfig extends BaseEntity {
    private String configCode;
    private String configName;
    private String configValue;
    private Long configScopeType;
    private Long configScopeId;
    private Long versionNo;
    private Long status;

    public String getConfigCode() { return configCode; }
    public void setConfigCode(final String configCode) { this.configCode = configCode; }
    public String getConfigName() { return configName; }
    public void setConfigName(final String configName) { this.configName = configName; }
    public String getConfigValue() { return configValue; }
    public void setConfigValue(final String configValue) { this.configValue = configValue; }
    public Long getConfigScopeType() { return configScopeType; }
    public void setConfigScopeType(final Long configScopeType) { this.configScopeType = configScopeType; }
    public Long getConfigScopeId() { return configScopeId; }
    public void setConfigScopeId(final Long configScopeId) { this.configScopeId = configScopeId; }
    public Long getVersionNo() { return versionNo; }
    public void setVersionNo(final Long versionNo) { this.versionNo = versionNo; }
    public Long getStatus() { return status; }
    public void setStatus(final Long status) { this.status = status; }
}
