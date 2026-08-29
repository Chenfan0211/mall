package com.mall.api.wms.dto;

import java.util.ArrayList;
import java.util.List;

/** 库存领域命令结果。失败时不会产生部分锁定。 */
public class InventoryLockResult {

    private boolean success;
    private String bizNo;
    private final List<InventoryLockDTO> locks = new ArrayList<>();

    public static InventoryLockResult success(final String bizNo, final List<InventoryLockDTO> locks) {
        final InventoryLockResult result = new InventoryLockResult();
        result.success = true;
        result.bizNo = bizNo;
        if (locks != null) {
            result.locks.addAll(locks);
        }
        return result;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getBizNo() {
        return bizNo;
    }

    public List<InventoryLockDTO> getLocks() {
        return List.copyOf(locks);
    }
}
