package com.mall.api.user.vo;

import jakarta.validation.constraints.NotBlank;

public class UserFileCompleteVO {

    @NotBlank
    private String idempotentKey;

    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
}
