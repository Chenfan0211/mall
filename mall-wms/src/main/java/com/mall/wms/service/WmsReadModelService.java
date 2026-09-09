package com.mall.wms.service;

import com.mall.api.wms.dto.WmsDeliveryRouteDTO;
import com.mall.api.wms.dto.WmsTaskDetailDTO;
import com.mall.api.wms.dto.WmsWorkbenchDTO;

public interface WmsReadModelService {

    WmsWorkbenchDTO getWorkbench(Long warehouseId);

    WmsTaskDetailDTO getTaskDetail(String taskType, Long taskId);

    WmsDeliveryRouteDTO getDeliveryRoute(Long deliveryId);
}
