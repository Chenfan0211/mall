package com.mall.supplier.service;

import com.mall.api.supplier.dto.DeliveryItemDTO;
import com.mall.api.supplier.dto.DeliveryOrderDTO;
import com.mall.api.supplier.vo.DeliveryItemQueryVO;
import com.mall.api.supplier.vo.DeliveryOrderQueryVO;
import com.mall.api.supplier.vo.DeliveryCreateVO;
import com.mall.api.supplier.vo.DeliveryArrivalProofVO;
import com.mall.api.supplier.vo.DeliveryShortageVO;
import com.mall.api.supplier.vo.DeliveryInboundResultVO;
import com.mall.api.supplier.dto.SupplierCommandResultDTO;
import com.mall.common.page.PageResult;

public interface DeliveryService {

    PageResult<DeliveryOrderDTO> pageDeliveryOrders(DeliveryOrderQueryVO query);

    DeliveryOrderDTO getDeliveryOrder(Long id);

    PageResult<DeliveryItemDTO> pageDeliveryItems(DeliveryItemQueryVO query);

    DeliveryItemDTO getDeliveryItem(Long id);

    java.util.List<DeliveryItemDTO> listDeliveryItems(Long deliveryId);

    SupplierCommandResultDTO createDelivery(DeliveryCreateVO command);

    SupplierCommandResultDTO submitArrivalProof(DeliveryArrivalProofVO command);

    SupplierCommandResultDTO submitShortage(DeliveryShortageVO command);

    SupplierCommandResultDTO submitDelivery(Long deliveryId, String idempotentKey);

    SupplierCommandResultDTO applyInboundResult(DeliveryInboundResultVO command);

    /** Internal WMS callback; bypasses HTTP subject scope but keeps domain validation and idempotency. */
    SupplierCommandResultDTO applyInboundResultFromWms(DeliveryInboundResultVO command);
}
