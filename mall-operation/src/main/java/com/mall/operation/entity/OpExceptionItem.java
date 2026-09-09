package com.mall.operation.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("op_exception_item")
public class OpExceptionItem extends BaseEntity {
    private Long exceptionId;
    private Long stationId;
    private Long leaderId;
    private Long orderId;
    private Long orderItemId;
    private String orderNo;
    private Long productId;
    private Long skuId;
    private Long deliveryStationId;
    private Long qty;
    private Long exceptionType;
    private String reason;
    private String idempotentKey;

    public Long getExceptionId() { return exceptionId; }
    public void setExceptionId(Long value) { exceptionId = value; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long value) { stationId = value; }
    public Long getLeaderId() { return leaderId; }
    public void setLeaderId(Long value) { leaderId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { orderId = value; }
    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(Long value) { orderItemId = value; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String value) { orderNo = value; }
    public Long getProductId() { return productId; }
    public void setProductId(Long value) { productId = value; }
    public Long getSkuId() { return skuId; }
    public void setSkuId(Long value) { skuId = value; }
    public Long getDeliveryStationId() { return deliveryStationId; }
    public void setDeliveryStationId(Long value) { deliveryStationId = value; }
    public Long getQty() { return qty; }
    public void setQty(Long value) { qty = value; }
    public Long getExceptionType() { return exceptionType; }
    public void setExceptionType(Long value) { exceptionType = value; }
    public String getReason() { return reason; }
    public void setReason(String value) { reason = value; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(String value) { idempotentKey = value; }
}
