package com.mall.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("wms_business_snapshot")
public class WmsBusinessSnapshot extends BaseEntity {

    private String businessType;
    private Long businessId;
    private Long productId;
    private Long skuId;
    private Long supplierId;
    private Long stationId;
    private Long accountId;
    private String productName;
    private String skuNo;
    private String skuName;
    private String specText;
    private String unitName;
    private String barcode;
    private String imageUrl;
    private String supplierName;
    private String stationName;
    private String stationAddress;
    private String stationContactName;
    private String stationContactMobile;
    private String accountName;
    private String locationName;

    public String getBusinessType() { return businessType; }
    public void setBusinessType(final String businessType) { this.businessType = businessType; }
    public Long getBusinessId() { return businessId; }
    public void setBusinessId(final Long businessId) { this.businessId = businessId; }
    public Long getProductId() { return productId; }
    public void setProductId(final Long productId) { this.productId = productId; }
    public Long getSkuId() { return skuId; }
    public void setSkuId(final Long skuId) { this.skuId = skuId; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(final Long supplierId) { this.supplierId = supplierId; }
    public Long getStationId() { return stationId; }
    public void setStationId(final Long stationId) { this.stationId = stationId; }
    public Long getAccountId() { return accountId; }
    public void setAccountId(final Long accountId) { this.accountId = accountId; }
    public String getProductName() { return productName; }
    public void setProductName(final String productName) { this.productName = productName; }
    public String getSkuNo() { return skuNo; }
    public void setSkuNo(final String skuNo) { this.skuNo = skuNo; }
    public String getSkuName() { return skuName; }
    public void setSkuName(final String skuName) { this.skuName = skuName; }
    public String getSpecText() { return specText; }
    public void setSpecText(final String specText) { this.specText = specText; }
    public String getUnitName() { return unitName; }
    public void setUnitName(final String unitName) { this.unitName = unitName; }
    public String getBarcode() { return barcode; }
    public void setBarcode(final String barcode) { this.barcode = barcode; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(final String imageUrl) { this.imageUrl = imageUrl; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(final String supplierName) { this.supplierName = supplierName; }
    public String getStationName() { return stationName; }
    public void setStationName(final String stationName) { this.stationName = stationName; }
    public String getStationAddress() { return stationAddress; }
    public void setStationAddress(final String stationAddress) { this.stationAddress = stationAddress; }
    public String getStationContactName() { return stationContactName; }
    public void setStationContactName(final String stationContactName) { this.stationContactName = stationContactName; }
    public String getStationContactMobile() { return stationContactMobile; }
    public void setStationContactMobile(final String stationContactMobile) { this.stationContactMobile = stationContactMobile; }
    public String getAccountName() { return accountName; }
    public void setAccountName(final String accountName) { this.accountName = accountName; }
    public String getLocationName() { return locationName; }
    public void setLocationName(final String locationName) { this.locationName = locationName; }
}
