package com.mall.api.user.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class UserFilePresignVO {

    @NotBlank
    private String fileName;
    @NotNull
    @Positive
    private Long fileSize;
    @NotBlank
    private String contentType;
    @NotBlank
    private String bizType;
    private String bizNo;
    @NotBlank
    private String idempotentKey;

    public String getFileName() { return fileName; }
    public void setFileName(final String fileName) { this.fileName = fileName; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(final Long fileSize) { this.fileSize = fileSize; }
    public String getContentType() { return contentType; }
    public void setContentType(final String contentType) { this.contentType = contentType; }
    public String getBizType() { return bizType; }
    public void setBizType(final String bizType) { this.bizType = bizType; }
    public String getBizNo() { return bizNo; }
    public void setBizNo(final String bizNo) { this.bizNo = bizNo; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
}
