package com.mall.wms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.mall.api.wms.dto.InboundItemDTO;
import com.mall.wms.entity.WmsBusinessSnapshot;
import com.mall.wms.mapper.WmsBusinessSnapshotMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WmsSnapshotReadServiceTest {

    @Mock
    private WmsBusinessSnapshotMapper snapshotMapper;

    @InjectMocks
    private WmsSnapshotReadService snapshotReadService;

    @Test
    void attach_populatesMatchingSnapshot() {
        final InboundItemDTO item = new InboundItemDTO();
        item.setId(781101L);
        final WmsBusinessSnapshot snapshot = new WmsBusinessSnapshot();
        snapshot.setBusinessId(781101L);
        snapshot.setProductName("赣南脐橙");
        snapshot.setSkuName("5kg装");
        when(snapshotMapper.selectList(any())).thenReturn(List.of(snapshot));

        snapshotReadService.attach(WmsSnapshotReadService.INBOUND_ITEM, List.of(item));

        assertNotNull(item.getSnapshot());
        assertEquals("赣南脐橙", item.getSnapshot().getProductName());
        assertEquals("5kg装", item.getSnapshot().getSkuName());
    }

    @Test
    void attach_emptyRows_skipsDatabaseQuery() {
        snapshotReadService.attach(WmsSnapshotReadService.INBOUND_ITEM, List.of());

        verifyNoInteractions(snapshotMapper);
    }
}
