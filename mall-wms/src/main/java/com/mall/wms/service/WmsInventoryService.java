package com.mall.wms.service;

import com.mall.api.wms.dto.InventoryDTO;
import com.mall.api.wms.dto.InventoryLockDTO;
import com.mall.api.wms.dto.InventoryLogDTO;
import com.mall.api.wms.dto.InventoryLockResult;
import com.mall.api.wms.dto.StocktakeOrderDTO;
import com.mall.api.wms.vo.WmsInventoryQueryVO;
import com.mall.api.wms.vo.InventoryLockCommandVO;
import java.util.List;
import com.mall.common.page.PageResult;

public interface WmsInventoryService {

    PageResult<InventoryDTO> pageInventories(WmsInventoryQueryVO query);

    InventoryDTO getInventory(Long id);

    PageResult<InventoryLockDTO> pageInventoryLocks(WmsInventoryQueryVO query);

    InventoryLockDTO getInventoryLock(Long id);

    PageResult<InventoryLogDTO> pageInventoryLogs(WmsInventoryQueryVO query);

    InventoryLogDTO getInventoryLog(Long id);

    PageResult<StocktakeOrderDTO> pageStocktakeOrders(WmsInventoryQueryVO query);

    StocktakeOrderDTO getStocktakeOrder(Long id);

    InventoryLockResult lock(String bizNo, List<InventoryLockCommandVO> items);

    void release(String bizNo);

    void confirmSold(String bizNo);

    int releaseOrphanLocks();
}
