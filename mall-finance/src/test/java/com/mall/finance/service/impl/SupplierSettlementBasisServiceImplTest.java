package com.mall.finance.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.finance.entity.FinSupplierInboundBasis;
import com.mall.finance.mapper.FinSupplierInboundBasisMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SupplierSettlementBasisServiceImplTest {

    @Mock
    private FinSupplierInboundBasisMapper mapper;

    @Test
    void recordInbound_keepsStableDeliveryAndPurchaseItemIdentity() {
        when(mapper.selectOne(any())).thenReturn(null);
        final SupplierSettlementBasisServiceImpl service = new SupplierSettlementBasisServiceImpl(mapper);

        service.recordInbound(11L, 22L, 33L, 44L, 5L, 1L, "RECEIVE-BATCH-1");

        final ArgumentCaptor<FinSupplierInboundBasis> captor = ArgumentCaptor.forClass(FinSupplierInboundBasis.class);
        verify(mapper).insert(captor.capture());
        final FinSupplierInboundBasis saved = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals(33L, saved.getDeliveryItemId());
        org.junit.jupiter.api.Assertions.assertEquals(44L, saved.getPurchaseItemId());
        org.junit.jupiter.api.Assertions.assertEquals("11:22:RECEIVE-BATCH-1", saved.getIdempotentKey());
    }
}
