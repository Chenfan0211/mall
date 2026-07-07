package com.mall.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("sale_publish_product_item")
public class SalePublishProductItem extends BaseEntity {

    private Long periodId;
    private Long publishSkuId;
    private Long cityId;
    private Long stationId;
    private Long productId;
    private Long skuId;
    private Long supplierId;
    private String productName;
    private String skuName;
    private Long frontCategoryId;
    private Long rootCategoryId;
    private String mainImageUrl;
    private String imageJson;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private BigDecimal minSalePrice;
    private BigDecimal maxSalePrice;
    private Long plannedStockQty;
    private Long soldQty;
    private Long lockedQty;
    private Long availableQty;
    private Long skuCount;
    private Long availableSkuCount;
    private Long representativeFlag;
    private LocalDate deliveryDate;
    private LocalDateTime saleStartTime;
    private LocalDateTime saleEndTime;
    private LocalDateTime actualCutoffTime;
    private Long sortNo;
    private Long status;

    public Long getPeriodId() {
        return periodId;
    }

    public void setPeriodId(final Long periodId) {
        this.periodId = periodId;
    }

    public Long getPublishSkuId() {
        return publishSkuId;
    }

    public void setPublishSkuId(final Long publishSkuId) {
        this.publishSkuId = publishSkuId;
    }

    public Long getCityId() {
        return cityId;
    }

    public void setCityId(final Long cityId) {
        this.cityId = cityId;
    }

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(final Long stationId) {
        this.stationId = stationId;
    }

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

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(final Long supplierId) {
        this.supplierId = supplierId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(final String productName) {
        this.productName = productName;
    }

    public String getSkuName() {
        return skuName;
    }

    public void setSkuName(final String skuName) {
        this.skuName = skuName;
    }

    public Long getFrontCategoryId() {
        return frontCategoryId;
    }

    public void setFrontCategoryId(final Long frontCategoryId) {
        this.frontCategoryId = frontCategoryId;
    }

    public Long getRootCategoryId() {
        return rootCategoryId;
    }

    public void setRootCategoryId(final Long rootCategoryId) {
        this.rootCategoryId = rootCategoryId;
    }

    public String getMainImageUrl() {
        return mainImageUrl;
    }

    public void setMainImageUrl(final String mainImageUrl) {
        this.mainImageUrl = mainImageUrl;
    }

    public String getImageJson() {
        return imageJson;
    }

    public void setImageJson(final String imageJson) {
        this.imageJson = imageJson;
    }

    public BigDecimal getSalePrice() {
        return salePrice;
    }

    public void setSalePrice(final BigDecimal salePrice) {
        this.salePrice = salePrice;
    }

    public BigDecimal getMarketPrice() {
        return marketPrice;
    }

    public void setMarketPrice(final BigDecimal marketPrice) {
        this.marketPrice = marketPrice;
    }

    public BigDecimal getMinSalePrice() {
        return minSalePrice;
    }

    public void setMinSalePrice(final BigDecimal minSalePrice) {
        this.minSalePrice = minSalePrice;
    }

    public BigDecimal getMaxSalePrice() {
        return maxSalePrice;
    }

    public void setMaxSalePrice(final BigDecimal maxSalePrice) {
        this.maxSalePrice = maxSalePrice;
    }

    public Long getPlannedStockQty() {
        return plannedStockQty;
    }

    public void setPlannedStockQty(final Long plannedStockQty) {
        this.plannedStockQty = plannedStockQty;
    }

    public Long getSoldQty() {
        return soldQty;
    }

    public void setSoldQty(final Long soldQty) {
        this.soldQty = soldQty;
    }

    public Long getLockedQty() {
        return lockedQty;
    }

    public void setLockedQty(final Long lockedQty) {
        this.lockedQty = lockedQty;
    }

    public Long getAvailableQty() {
        return availableQty;
    }

    public void setAvailableQty(final Long availableQty) {
        this.availableQty = availableQty;
    }

    public Long getSkuCount() {
        return skuCount;
    }

    public void setSkuCount(final Long skuCount) {
        this.skuCount = skuCount;
    }

    public Long getAvailableSkuCount() {
        return availableSkuCount;
    }

    public void setAvailableSkuCount(final Long availableSkuCount) {
        this.availableSkuCount = availableSkuCount;
    }

    public Long getRepresentativeFlag() {
        return representativeFlag;
    }

    public void setRepresentativeFlag(final Long representativeFlag) {
        this.representativeFlag = representativeFlag;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(final LocalDate deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    public LocalDateTime getSaleStartTime() {
        return saleStartTime;
    }

    public void setSaleStartTime(final LocalDateTime saleStartTime) {
        this.saleStartTime = saleStartTime;
    }

    public LocalDateTime getSaleEndTime() {
        return saleEndTime;
    }

    public void setSaleEndTime(final LocalDateTime saleEndTime) {
        this.saleEndTime = saleEndTime;
    }

    public LocalDateTime getActualCutoffTime() {
        return actualCutoffTime;
    }

    public void setActualCutoffTime(final LocalDateTime actualCutoffTime) {
        this.actualCutoffTime = actualCutoffTime;
    }

    public Long getSortNo() {
        return sortNo;
    }

    public void setSortNo(final Long sortNo) {
        this.sortNo = sortNo;
    }

    public Long getStatus() {
        return status;
    }

    public void setStatus(final Long status) {
        this.status = status;
    }
}
