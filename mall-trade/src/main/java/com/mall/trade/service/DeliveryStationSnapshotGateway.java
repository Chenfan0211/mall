package com.mall.trade.service;

import com.mall.api.wms.dto.DeliveryStationDTO;

/** Trade 读取 WMS 配送批次事实的端口。 */
public interface DeliveryStationSnapshotGateway {
    DeliveryStationDTO getDeliveryStation(Long deliveryStationId);
}
