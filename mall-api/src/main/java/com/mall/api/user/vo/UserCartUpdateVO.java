package com.mall.api.user.vo;

import jakarta.validation.constraints.Min;
public class UserCartUpdateVO {

    @Min(value = 1, message = "数量必须大于0")
    private Long qty;

    private Long selectedFlag;

    public Long getQty() {
        return qty;
    }

    public void setQty(final Long qty) {
        this.qty = qty;
    }

    public Long getSelectedFlag() {
        return selectedFlag;
    }

    public void setSelectedFlag(final Long selectedFlag) {
        this.selectedFlag = selectedFlag;
    }
}
