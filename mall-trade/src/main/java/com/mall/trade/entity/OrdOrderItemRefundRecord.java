package com.mall.trade.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("ord_order_item_refund_record")
public class OrdOrderItemRefundRecord extends BaseEntity {

    private String refundNo;
    private Long afterSaleId;
    private Long orderItemId;
    private Long refundQty;

    public String getRefundNo() { return refundNo; }
    public void setRefundNo(final String refundNo) { this.refundNo = refundNo; }
    public Long getAfterSaleId() { return afterSaleId; }
    public void setAfterSaleId(final Long afterSaleId) { this.afterSaleId = afterSaleId; }
    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(final Long orderItemId) { this.orderItemId = orderItemId; }
    public Long getRefundQty() { return refundQty; }
    public void setRefundQty(final Long refundQty) { this.refundQty = refundQty; }
}
