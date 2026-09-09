package com.mall.api.trade.vo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.LinkedHashSet;
import java.util.Set;

/** 订单交付确认的唯一领域命令。操作主体仅由可信调用方填充。 */
public class OrderDeliveryConfirmCommandVO {
    public static final Long SOURCE_USER = 1L;
    public static final Long SOURCE_STATION = 2L;

    @NotNull private Long orderId;
    @NotNull private Long orderItemId;
    @NotNull private Long deliveryStationId;
    @NotNull @Min(1) private Long qty;
    @NotNull private Long sourceType;
    @NotBlank private String idempotentKey;
    @NotNull private OperatorContext operatorContext;
    private String remark;
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { orderId = value; }
    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(Long value) { orderItemId = value; }
    public Long getDeliveryStationId() { return deliveryStationId; }
    public void setDeliveryStationId(Long value) { deliveryStationId = value; }
    public Long getQty() { return qty; }
    public void setQty(Long value) { qty = value; }
    public Long getSourceType() { return sourceType; }
    public void setSourceType(Long value) { sourceType = value; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(String value) { idempotentKey = value; }
    public OperatorContext getOperatorContext() { return operatorContext; }
    public void setOperatorContext(OperatorContext value) { operatorContext = value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { remark = value; }

    public static class OperatorContext {
        private Long operatorId;
        private Long subjectType;
        private Long subjectId;
        private Long operatorType;
        private Set<Long> stationIds = new LinkedHashSet<>();
        private boolean allPlatform;
        public static OperatorContext station(Long operatorId, Long stationId) {
            OperatorContext context = new OperatorContext();
            context.setOperatorId(operatorId); context.setSubjectType(4L); context.setSubjectId(stationId);
            context.setOperatorType(5L);
            context.setStationIds(Set.of(stationId)); return context;
        }
        public Long getOperatorId() { return operatorId; }
        public void setOperatorId(Long value) { operatorId = value; }
        public Long getSubjectType() { return subjectType; }
        public void setSubjectType(Long value) { subjectType = value; }
        public Long getSubjectId() { return subjectId; }
        public void setSubjectId(Long value) { subjectId = value; }
        public Long getOperatorType() { return operatorType; }
        public void setOperatorType(Long value) { operatorType = value; }
        public Set<Long> getStationIds() { return Set.copyOf(stationIds); }
        public void setStationIds(Set<Long> value) { stationIds = value == null ? new LinkedHashSet<>() : new LinkedHashSet<>(value); }
        public boolean isAllPlatform() { return allPlatform; }
        public void setAllPlatform(boolean value) { allPlatform = value; }
    }
}
