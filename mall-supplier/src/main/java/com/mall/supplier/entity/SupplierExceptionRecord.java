package com.mall.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

/** 供应链异常中心记录，处理动作必须回到采购领域命令。 */
@TableName("op_exception_record")
public class SupplierExceptionRecord extends BaseEntity {
    private String exceptionNo;
    private Long exceptionType;
    private Long priority;
    private String sourceModule;
    private String sourceBizType;
    private String sourceBizNo;
    private Long supplierId;
    private Long warehouseId;
    private Long status;
    private String title;
    private String description;

    public String getExceptionNo() { return exceptionNo; }
    public void setExceptionNo(final String value) { this.exceptionNo = value; }
    public Long getExceptionType() { return exceptionType; }
    public void setExceptionType(final Long value) { this.exceptionType = value; }
    public Long getPriority() { return priority; }
    public void setPriority(final Long value) { this.priority = value; }
    public String getSourceModule() { return sourceModule; }
    public void setSourceModule(final String value) { this.sourceModule = value; }
    public String getSourceBizType() { return sourceBizType; }
    public void setSourceBizType(final String value) { this.sourceBizType = value; }
    public String getSourceBizNo() { return sourceBizNo; }
    public void setSourceBizNo(final String value) { this.sourceBizNo = value; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(final Long value) { this.supplierId = value; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(final Long value) { this.warehouseId = value; }
    public Long getStatus() { return status; }
    public void setStatus(final Long value) { this.status = value; }
    public String getTitle() { return title; }
    public void setTitle(final String value) { this.title = value; }
    public String getDescription() { return description; }
    public void setDescription(final String value) { this.description = value; }
}
