package com.mall.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("sys_operation_log")
public class SysOperationLog extends BaseEntity {
    private String logNo;
    private Long accountId;
    private Long subjectType;
    private Long subjectId;
    private Long roleId;
    private String portalCode;
    private String moduleCode;
    private String actionCode;
    private String actionName;
    private String authority;
    private String dataScopeJson;
    private String bizType;
    private String bizNo;
    private String idempotentKey;
    private String beforeStatus;
    private String afterStatus;
    private String reason;
    private Long resultStatus;
    private String failReason;
    private String ip;
    private String traceId;
    private String environmentMode;

    public String getLogNo() { return logNo; }
    public void setLogNo(final String logNo) { this.logNo = logNo; }
    public Long getAccountId() { return accountId; }
    public void setAccountId(final Long accountId) { this.accountId = accountId; }
    public Long getSubjectType() { return subjectType; }
    public void setSubjectType(final Long subjectType) { this.subjectType = subjectType; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(final Long subjectId) { this.subjectId = subjectId; }
    public Long getRoleId() { return roleId; }
    public void setRoleId(final Long roleId) { this.roleId = roleId; }
    public String getPortalCode() { return portalCode; }
    public void setPortalCode(final String portalCode) { this.portalCode = portalCode; }
    public String getModuleCode() { return moduleCode; }
    public void setModuleCode(final String moduleCode) { this.moduleCode = moduleCode; }
    public String getActionCode() { return actionCode; }
    public void setActionCode(final String actionCode) { this.actionCode = actionCode; }
    public String getActionName() { return actionName; }
    public void setActionName(final String actionName) { this.actionName = actionName; }
    public String getAuthority() { return authority; }
    public void setAuthority(final String authority) { this.authority = authority; }
    public String getDataScopeJson() { return dataScopeJson; }
    public void setDataScopeJson(final String dataScopeJson) { this.dataScopeJson = dataScopeJson; }
    public String getBizType() { return bizType; }
    public void setBizType(final String bizType) { this.bizType = bizType; }
    public String getBizNo() { return bizNo; }
    public void setBizNo(final String bizNo) { this.bizNo = bizNo; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
    public String getBeforeStatus() { return beforeStatus; }
    public void setBeforeStatus(final String beforeStatus) { this.beforeStatus = beforeStatus; }
    public String getAfterStatus() { return afterStatus; }
    public void setAfterStatus(final String afterStatus) { this.afterStatus = afterStatus; }
    public String getReason() { return reason; }
    public void setReason(final String reason) { this.reason = reason; }
    public Long getResultStatus() { return resultStatus; }
    public void setResultStatus(final Long resultStatus) { this.resultStatus = resultStatus; }
    public String getFailReason() { return failReason; }
    public void setFailReason(final String failReason) { this.failReason = failReason; }
    public String getIp() { return ip; }
    public void setIp(final String ip) { this.ip = ip; }
    public String getTraceId() { return traceId; }
    public void setTraceId(final String traceId) { this.traceId = traceId; }
    public String getEnvironmentMode() { return environmentMode; }
    public void setEnvironmentMode(final String environmentMode) { this.environmentMode = environmentMode; }
}
