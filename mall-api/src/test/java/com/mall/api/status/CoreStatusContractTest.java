package com.mall.api.status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CoreStatusContractTest {

    @Test
    void generatedEnumsExposeSqlCodesAndChineseLabels() throws Exception {
        assertEnum("OrderTradeStatus", Map.of(
                10L, "待支付", 20L, "已支付", 30L, "已关闭", 40L, "已取消", 50L, "已完成"));
        assertEnum("PurchaseOrderStatus", Map.of(
                10L, "待确认", 20L, "已确认", 30L, "待送货", 40L, "送货中", 50L, "已收货"));
        assertEnum("SupplierDeliveryOrderStatus", Map.of(
                10L, "待送货", 20L, "送货中", 30L, "已到仓", 40L, "已收货", 50L, "已关闭"));
        assertEnum("WmsInboundOrderStatus", Map.of(
                10L, "待到仓", 20L, "待收货", 30L, "收货中", 40L, "已收货待上架", 50L, "上架中", 60L, "已上架可售"));
    }

    @Test
    void everyRequiredCoreStatusHasANumericCodeContract() throws Exception {
        final Class<?> codeStatusType = loadType("CodeStatus");
        for (String type : new String[] {
                "OrderTradeStatus", "OrderPayStatus", "OrderFulfillmentStatus",
                "PaymentTradeStatus", "RefundTradeStatus", "InventorySagaStatus",
                "PurchaseOrderStatus", "SupplierDeliveryOrderStatus", "WmsInboundOrderStatus",
                "WmsPickTaskStatus", "WmsRecheckStatus", "WmsLoadingOrderStatus",
                "WmsOutboundOrderStatus", "WmsDeliveryOrderStatus", "WmsDeliveryStationStatus"
        }) {
            Class<?> enumType = loadType(type);
            assertTrue(enumType.isEnum(), type + " must be an enum");
            assertTrue(codeStatusType.isAssignableFrom(enumType), type + " must implement CodeStatus");
        }
    }

    private void assertEnum(final String type, final Map<Long, String> expected) throws Exception {
        final Class<?> enumType = loadType(type);
        final Method getCode = enumType.getMethod("getCode");
        final Method getDesc = enumType.getMethod("getDesc");
        final Map<Long, String> actual = new LinkedHashMap<>();
        for (Object constant : enumType.getEnumConstants()) {
            actual.put((Long) getCode.invoke(constant), (String) getDesc.invoke(constant));
        }
        assertEquals(expected, actual);
    }

    private Class<?> loadType(final String simpleName) {
        Class<?> result = null;
        try {
            result = Class.forName("com.mall.api.status." + simpleName);
        } catch (ClassNotFoundException ignored) {
            // RED 阶段以断言失败表达“共享契约缺失”，避免测试因未处理异常而中断。
        }
        assertNotNull(result, simpleName + " shared status contract is missing");
        return result;
    }
}
