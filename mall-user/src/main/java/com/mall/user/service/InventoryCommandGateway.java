package com.mall.user.service;

import com.mall.api.wms.dto.InventoryLockResult;
import com.mall.api.wms.vo.InventoryLockCommandVO;
import java.util.List;

/** 用户交易侧访问 WMS 库存领域的端口，禁止直接操作库存表。 */
public interface InventoryCommandGateway {

    InventoryLockResult lock(String bizNo, List<InventoryLockCommandVO> items, Long accountId);

    void release(String bizNo, Long accountId, String idempotentKey);

    void confirmSold(String bizNo, Long accountId, String idempotentKey);
}
