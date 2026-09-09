package com.mall.finance.service;

/** 财务域读取订单商品行的最小快照，禁止直接访问订单表。 */
public interface OrderItemSnapshotGateway {

    Snapshot getOrderItem(Long orderItemId);

    record Snapshot(Long orderId, Long qty) {
    }
}
