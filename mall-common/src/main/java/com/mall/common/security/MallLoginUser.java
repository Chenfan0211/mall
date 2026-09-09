package com.mall.common.security;

import java.io.Serializable;

public class MallLoginUser implements Serializable {

    private Long accountId;
    private Long subjectType;
    private Long subjectId;
    private String username;
    private String portalCode;

    public MallLoginUser(final Long accountId, final String username) {
        this(accountId, username, null);
    }

    public MallLoginUser(final Long accountId, final String username, final String portalCode) {
        this.accountId = accountId;
        this.username = username;
        this.portalCode = portalCode;
    }

    public MallLoginUser(final Long accountId, final String username, final String portalCode,
            final Long subjectType, final Long subjectId) {
        this(accountId, username, portalCode);
        this.subjectType = subjectType;
        this.subjectId = subjectId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(final Long accountId) {
        this.accountId = accountId;
    }

    public Long getSubjectType() { return subjectType; }
    public void setSubjectType(final Long subjectType) { this.subjectType = subjectType; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(final Long subjectId) { this.subjectId = subjectId; }

    public String getUsername() {
        return username;
    }

    public void setUsername(final String username) {
        this.username = username;
    }

    public String getPortalCode() {
        return portalCode;
    }

    public void setPortalCode(final String portalCode) {
        this.portalCode = portalCode;
    }
}
