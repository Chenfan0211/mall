package com.mall.api.wms.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class InventoryLockRequestVO {

    @NotBlank(message = "业务编号不能为空")
    private String bizNo;

    @Valid
    @NotEmpty(message = "锁定明细不能为空")
    private List<InventoryLockCommandVO> items;

    public String getBizNo() { return bizNo; }
    public void setBizNo(final String bizNo) { this.bizNo = bizNo; }
    public List<InventoryLockCommandVO> getItems() { return items; }
    public void setItems(final List<InventoryLockCommandVO> items) { this.items = items; }
}
