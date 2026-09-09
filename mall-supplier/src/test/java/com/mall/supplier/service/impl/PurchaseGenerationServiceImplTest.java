package com.mall.supplier.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mall.supplier.entity.PurPurchaseItem;
import com.mall.supplier.entity.PurPurchaseOrder;
import com.mall.supplier.mapper.PurPurchaseItemMapper;
import com.mall.supplier.mapper.PurPurchaseOrderMapper;
import com.mall.supplier.mapper.PurPurchaseSourceLogMapper;
import com.mall.supplier.service.PurchaseGenerationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PurchaseGenerationServiceImplTest {

    @Mock
    private PurPurchaseOrderMapper purchaseOrderMapper;

    @Mock
    private PurPurchaseItemMapper purchaseItemMapper;

    @Mock
    private PurPurchaseSourceLogMapper sourceLogMapper;

    @Test
    void generateCreatesOnePurchasePerSupplierFromStableClosedPeriodLines() {
        when(purchaseOrderMapper.selectOne(any())).thenReturn(null);
        final PurchaseGenerationServiceImpl service =
                new PurchaseGenerationServiceImpl(purchaseOrderMapper, purchaseItemMapper, sourceLogMapper);
        final PurchaseGenerationService.Command command = new PurchaseGenerationService.Command(
                755001L, "PERIOD_1", 2L, 780001L, 1L, 10L, LocalDate.of(2026, 9, 3),
                List.of(
                        new PurchaseGenerationService.Item(756001L, 750001L, 751001L, 770001L,
                                new BigDecimal("3.50"), 4L),
                        new PurchaseGenerationService.Item(756002L, 750002L, 751002L, 770001L,
                                new BigDecimal("2.00"), 2L)));

        assertEquals(1, service.generate(command, "SALE-CLOSED-PERIOD_1"));

        final ArgumentCaptor<PurPurchaseOrder> order = ArgumentCaptor.forClass(PurPurchaseOrder.class);
        org.mockito.Mockito.verify(purchaseOrderMapper).insert(order.capture());
        assertEquals("PUR_SYS_PERIOD_1_770001", order.getValue().getPurchaseNo());
        final ArgumentCaptor<PurPurchaseItem> items = ArgumentCaptor.forClass(PurPurchaseItem.class);
        org.mockito.Mockito.verify(purchaseItemMapper, org.mockito.Mockito.times(2)).insert(items.capture());
        assertEquals(List.of(4L, 2L), items.getAllValues().stream().map(PurPurchaseItem::getPurchaseQty).toList());
    }
}
