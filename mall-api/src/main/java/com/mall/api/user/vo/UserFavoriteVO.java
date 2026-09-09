package com.mall.api.user.vo;

import jakarta.validation.constraints.NotNull;

public class UserFavoriteVO {

    @NotNull(message = "商品ID不能为空")
    private Long productId;

    private Long skuId;
    private Long stationId;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(final Long productId) {
        this.productId = productId;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(final Long skuId) {
        this.skuId = skuId;
    }

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(final Long stationId) {
        this.stationId = stationId;
    }
}
