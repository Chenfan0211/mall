package com.mall.sale.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.common.exception.BusinessException;
import com.mall.sale.mapper.SalePublishSkuMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SaleInventoryProjectionServiceTest {

    @Test
    void lockedEventAggregatesSamePeriodSkuBeforeIncrementingProjection() {
        final SalePublishSkuMapper mapper = Mockito.mock(SalePublishSkuMapper.class);
        final SaleInventoryProjectionService service = new SaleInventoryProjectionService(mapper);
        when(mapper.increaseLocked(11L, 21L, 5L)).thenReturn(1);

        service.apply("INVENTORY_LOCKED", List.of(
                new SaleInventoryProjectionService.Item(11L, 21L, 2L),
                new SaleInventoryProjectionService.Item(11L, 21L, 3L)));

        verify(mapper, times(1)).increaseLocked(11L, 21L, 5L);
    }

    @Test
    void releasedEventRejectsProjectionUnderflow() {
        final SalePublishSkuMapper mapper = Mockito.mock(SalePublishSkuMapper.class);
        final SaleInventoryProjectionService service = new SaleInventoryProjectionService(mapper);
        when(mapper.decreaseLocked(11L, 21L, 3L)).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.apply("INVENTORY_RELEASED",
                List.of(new SaleInventoryProjectionService.Item(11L, 21L, 3L))));
    }

    @Test
    void soldEventMovesLockedQuantityToSoldAtomically() {
        final SalePublishSkuMapper mapper = Mockito.mock(SalePublishSkuMapper.class);
        final SaleInventoryProjectionService service = new SaleInventoryProjectionService(mapper);
        when(mapper.moveLockedToSold(11L, 21L, 4L)).thenReturn(1);

        service.apply("INVENTORY_SOLD",
                List.of(new SaleInventoryProjectionService.Item(11L, 21L, 4L)));

        verify(mapper).moveLockedToSold(11L, 21L, 4L);
    }

    @Test
    void invalidOrUnsupportedProjectionCommandIsRejected() {
        final SaleInventoryProjectionService service = new SaleInventoryProjectionService(
                Mockito.mock(SalePublishSkuMapper.class));

        assertThrows(IllegalArgumentException.class,
                () -> service.apply("UNKNOWN", List.of(new SaleInventoryProjectionService.Item(1L, 2L, 1L))));
        assertThrows(IllegalArgumentException.class,
                () -> service.apply("INVENTORY_LOCKED",
                        List.of(new SaleInventoryProjectionService.Item(1L, 2L, 0L))));
    }
}
