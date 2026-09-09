package com.mall.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.finance.entity.FinSupplierInboundBasis;
import com.mall.finance.mapper.FinSupplierInboundBasisMapper;
import com.mall.finance.service.SupplierSettlementBasisService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 收货结算依据只通过该领域服务落库，幂等键对应一条结算依据记录。
 * 金额由后续对账任务按采购价格补齐，不能在事件消费端臆造金额。
 */
@Service
public class SupplierSettlementBasisServiceImpl implements SupplierSettlementBasisService {
    private final FinSupplierInboundBasisMapper mapper;

    public SupplierSettlementBasisServiceImpl(final FinSupplierInboundBasisMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void recordInbound(final Long deliveryId, final Long inboundId, final Long receivedQty,
            final Long rejectedQty, final String idempotentKey) {
        if (deliveryId == null || !hasText(idempotentKey) || receivedQty == null || rejectedQty == null
                || receivedQty < 0 || rejectedQty < 0) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "收货结算依据参数不完整");
        }
        if (mapper.selectOne(new LambdaQueryWrapper<FinSupplierInboundBasis>()
                .eq(FinSupplierInboundBasis::getDeliveryId, deliveryId)
                .eq(FinSupplierInboundBasis::getIdempotentKey, idempotentKey)) != null) {
            return;
        }
        final FinSupplierInboundBasis basis = new FinSupplierInboundBasis();
        basis.setId(IdWorker.getId());
        basis.setDeliveryId(deliveryId);
        basis.setInboundId(inboundId);
        basis.setReceivedQty(receivedQty);
        basis.setRejectedQty(rejectedQty);
        basis.setIdempotentKey(idempotentKey);
        basis.setCreateTime(java.time.LocalDateTime.now());
        basis.setUpdateTime(java.time.LocalDateTime.now());
        basis.setDeleted(0L);
        mapper.insert(basis);
    }

    @Override
    @Transactional
    public void recordInbound(final Long deliveryId, final Long inboundId, final Long deliveryItemId,
            final Long purchaseItemId, final Long receivedQty, final Long rejectedQty,
            final String receiveBatchKey) {
        if (deliveryId == null || inboundId == null || deliveryItemId == null || purchaseItemId == null
                || receiveBatchKey == null || receiveBatchKey.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "收货结算商品行参数不完整");
        }
        final String idempotentKey = deliveryId + ":" + inboundId + ":" + receiveBatchKey;
        if (mapper.selectOne(new LambdaQueryWrapper<FinSupplierInboundBasis>()
                .eq(FinSupplierInboundBasis::getDeliveryId, deliveryId)
                .eq(FinSupplierInboundBasis::getInboundId, inboundId)
                .eq(FinSupplierInboundBasis::getDeliveryItemId, deliveryItemId)
                .eq(FinSupplierInboundBasis::getIdempotentKey, idempotentKey)) != null) {
            return;
        }
        final FinSupplierInboundBasis basis = new FinSupplierInboundBasis();
        basis.setId(IdWorker.getId());
        basis.setDeliveryId(deliveryId);
        basis.setInboundId(inboundId);
        basis.setDeliveryItemId(deliveryItemId);
        basis.setPurchaseItemId(purchaseItemId);
        basis.setReceivedQty(receivedQty);
        basis.setRejectedQty(rejectedQty);
        basis.setIdempotentKey(idempotentKey);
        basis.setCreateTime(java.time.LocalDateTime.now());
        basis.setUpdateTime(java.time.LocalDateTime.now());
        basis.setDeleted(0L);
        mapper.insert(basis);
    }

    private boolean hasText(final String value) { return value != null && !value.isBlank(); }
}
