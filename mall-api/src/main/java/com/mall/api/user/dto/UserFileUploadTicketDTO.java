package com.mall.api.user.dto;

import java.time.LocalDateTime;
import java.util.Map;

public class UserFileUploadTicketDTO {

    private String fileNo;
    private String uploadUrl;
    private Map<String, String> formData;
    private LocalDateTime expiresAt;

    public String getFileNo() { return fileNo; }
    public void setFileNo(final String fileNo) { this.fileNo = fileNo; }
    public String getUploadUrl() { return uploadUrl; }
    public void setUploadUrl(final String uploadUrl) { this.uploadUrl = uploadUrl; }
    public Map<String, String> getFormData() { return formData; }
    public void setFormData(final Map<String, String> formData) { this.formData = formData; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(final LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
