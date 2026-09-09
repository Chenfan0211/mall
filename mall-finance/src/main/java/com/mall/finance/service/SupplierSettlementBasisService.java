package com.mall.finance.service;

/** 财务结算依据领域命令，由供应链收货事件驱动。 */
public interface SupplierSettlementBasisService {
    void recordInbound(Long deliveryId, Long inboundId, Long receivedQty, Long rejectedQty, String idempotentKey);

    default void recordInbound(final Long deliveryId, final Long inboundId, final Long deliveryItemId,
            final Long purchaseItemId, final Long receivedQty, final Long rejectedQty,
            final String receiveBatchKey) {
        recordInbound(deliveryId, inboundId, receivedQty, rejectedQty,
                deliveryId + ":" + inboundId + ":" + receiveBatchKey + ":" + deliveryItemId);
    }
}
