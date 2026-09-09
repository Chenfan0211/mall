package com.mall.api.supplier.dto;

public class SupplierCommandResultDTO {
    private Long id;
    private String resultNo;
    private Long status;
    private String idempotentKey;
    public Long getId() { return id; }
    public void setId(Long v) { id = v; }
    public String getResultNo() { return resultNo; }
    public void setResultNo(String v) { resultNo = v; }
    public Long getStatus() { return status; }
    public void setStatus(Long v) { status = v; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(String v) { idempotentKey = v; }
}
