package com.mall.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.operation.command.OperationExceptionCommand;
import com.mall.api.operation.dto.ExceptionRecordDTO;
import com.mall.api.operation.vo.ExceptionRecordQueryVO;
import com.mall.api.station.vo.StationExceptionSubmitVO;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.audit.OperationAuditEventFactory;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.CurrentUser;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.MallLoginUser;
import com.mall.operation.convert.OperationConvert;
import com.mall.operation.entity.OpExceptionItem;
import com.mall.operation.entity.OpExceptionRecord;
import com.mall.operation.mapper.OpExceptionItemMapper;
import com.mall.operation.mapper.OpExceptionRecordMapper;
import com.mall.operation.service.ExceptionRecordService;
import com.mall.operation.service.TradeOrderItemSnapshotGateway;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class ExceptionRecordServiceImpl implements ExceptionRecordService, OperationExceptionCommand {

    private static final Long STATION_SUBJECT = 4L;
    private static final Long LEADER_SUBJECT = 5L;
    private static final Long WAIT_PICKUP = 60L;
    private static final Long STATUS_PENDING = 10L;
    private static final Long PRIORITY_NORMAL = 2L;

    private final OpExceptionRecordMapper exceptionRecordMapper;
    private final OpExceptionItemMapper exceptionItemMapper;
    private final TradeOrderItemSnapshotGateway orderItemGateway;
    private final OperationConvert operationConvert;
    private final OutboxPublisher outboxPublisher;

    public ExceptionRecordServiceImpl(
            final OpExceptionRecordMapper exceptionRecordMapper,
            final OpExceptionItemMapper exceptionItemMapper,
            final TradeOrderItemSnapshotGateway orderItemGateway,
            final OperationConvert operationConvert,
            final OutboxPublisher outboxPublisher) {
        this.exceptionRecordMapper = exceptionRecordMapper;
        this.exceptionItemMapper = exceptionItemMapper;
        this.orderItemGateway = orderItemGateway;
        this.operationConvert = operationConvert;
        this.outboxPublisher = outboxPublisher;
    }

    @Override
    public PageResult<ExceptionRecordDTO> pageExceptionRecords(final ExceptionRecordQueryVO query) {
        final ExceptionRecordQueryVO safeQuery = query == null ? new ExceptionRecordQueryVO() : query;
        final LambdaQueryWrapper<OpExceptionRecord> wrapper = new LambdaQueryWrapper<OpExceptionRecord>()
                .eq(safeQuery.getExceptionType() != null, OpExceptionRecord::getExceptionType,
                        safeQuery.getExceptionType())
                .eq(safeQuery.getPriority() != null, OpExceptionRecord::getPriority, safeQuery.getPriority())
                .eq(safeQuery.getStatus() != null, OpExceptionRecord::getStatus, safeQuery.getStatus())
                .eq(StringUtils.hasText(safeQuery.getSourceModule()), OpExceptionRecord::getSourceModule,
                        safeQuery.getSourceModule())
                .eq(StringUtils.hasText(safeQuery.getSourceBizType()), OpExceptionRecord::getSourceBizType,
                        safeQuery.getSourceBizType())
                .eq(safeQuery.getCityId() != null, OpExceptionRecord::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getSupplierId() != null, OpExceptionRecord::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getStationId() != null, OpExceptionRecord::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getWarehouseId() != null, OpExceptionRecord::getWarehouseId, safeQuery.getWarehouseId())
                .eq(safeQuery.getOwnerAccountId() != null, OpExceptionRecord::getOwnerAccountId,
                        safeQuery.getOwnerAccountId())
                .orderByAsc(OpExceptionRecord::getPriority)
                .orderByAsc(OpExceptionRecord::getStatus)
                .orderByDesc(OpExceptionRecord::getId);
        final Page<OpExceptionRecord> page = exceptionRecordMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(
                page.getTotal(),
                page.getRecords().stream().map(operationConvert::toExceptionRecordDTO).toList());
    }

    @Override
    public ExceptionRecordDTO getExceptionRecord(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "异常ID不能为空");
        }
        final OpExceptionRecord record = exceptionRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "异常记录不存在");
        }
        return operationConvert.toExceptionRecordDTO(record);
    }

    @Override
    @Transactional
    public ExceptionRecordDTO reportStationException(final StationExceptionSubmitVO command) {
        validateCommand(command);
        final MallLoginUser user = currentSubject();
        final OrderItemDTO orderItem = orderItemGateway.getOrderItem(command.getOrderItemId());
        validateOwnershipAndState(user, orderItem);
        final long exceptionType = exceptionType(command.getExceptionType());
        final List<OpExceptionItem> locked = exceptionItemMapper.selectByOrderItemForUpdate(
                orderItem.getStationId(), orderItem.getId());
        final OpExceptionItem replay = locked.stream()
                .filter(row -> command.getIdempotentKey().equals(row.getIdempotentKey()))
                .findFirst().orElse(null);
        if (replay != null) {
            if (!Objects.equals(replay.getQty(), command.getQty())
                    || !Objects.equals(replay.getExceptionType(), exceptionType)
                    || !Objects.equals(replay.getReason(), command.getReason())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "幂等键已绑定其他异常内容");
            }
            return getExceptionRecord(replay.getExceptionId());
        }
        final long alreadyReported = locked.stream().map(OpExceptionItem::getQty)
                .filter(Objects::nonNull).mapToLong(Long::longValue).sum();
        final long available = safe(orderItem.getQty()) - safe(orderItem.getPickedQty())
                - safe(orderItem.getRefundedQty()) - alreadyReported;
        if (command.getQty() > available) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "异常数量超过尚未处理的订单商品数量");
        }

        final LocalDateTime now = LocalDateTime.now();
        final OpExceptionRecord record = new OpExceptionRecord();
        record.setId(IdWorker.getId());
        record.setExceptionNo("EX" + IdWorker.getIdStr());
        record.setExceptionType(exceptionType);
        record.setPriority(PRIORITY_NORMAL);
        record.setSourceModule("mall-station");
        record.setSourceBizType("order_item");
        record.setSourceBizNo(StringUtils.hasText(orderItem.getOrderItemNo())
                ? orderItem.getOrderItemNo() : String.valueOf(orderItem.getId()));
        record.setCityId(orderItem.getCityId());
        record.setStationId(orderItem.getStationId());
        record.setOwnerAccountId(user.getAccountId());
        record.setStatus(STATUS_PENDING);
        record.setTitle(orderItem.getProductName() + " " + exceptionTypeLabel(exceptionType)
                + command.getQty() + "件");
        record.setDescription(command.getReason());
        record.setCreateTime(now);
        record.setUpdateTime(now);
        record.setDeleted(0L);
        exceptionRecordMapper.insert(record);

        final OpExceptionItem detail = new OpExceptionItem();
        detail.setId(IdWorker.getId());
        detail.setExceptionId(record.getId());
        detail.setStationId(orderItem.getStationId());
        detail.setLeaderId(Objects.equals(user.getSubjectType(), LEADER_SUBJECT) ? user.getSubjectId() : null);
        detail.setOrderId(orderItem.getOrderId());
        detail.setOrderItemId(orderItem.getId());
        detail.setOrderNo(orderItem.getOrderNo());
        detail.setProductId(orderItem.getProductId());
        detail.setSkuId(orderItem.getSkuId());
        detail.setDeliveryStationId(orderItem.getDeliveryStationId());
        detail.setQty(command.getQty());
        detail.setExceptionType(exceptionType);
        detail.setReason(command.getReason());
        detail.setIdempotentKey(command.getIdempotentKey());
        detail.setCreateTime(now);
        detail.setUpdateTime(now);
        detail.setDeleted(0L);
        exceptionItemMapper.insert(detail);

        outboxPublisher.enqueue(new EventEnvelope("STATION_EXCEPTION_REPORTED-" + detail.getId(), null,
                String.valueOf(detail.getId()), "STATION_EXCEPTION_REPORTED", 1, now,
                Map.of("exceptionId", record.getId(), "orderItemId", orderItem.getId(),
                        "stationId", orderItem.getStationId(), "qty", command.getQty())));
        outboxPublisher.enqueue(OperationAuditEventFactory.success(
                "station:exception:report", "STATION_EXCEPTION", record.getExceptionNo(),
                "NONE", "PENDING", command.getIdempotentKey(), command.getReason()));
        return operationConvert.toExceptionRecordDTO(record);
    }

    private void validateCommand(final StationExceptionSubmitVO command) {
        if (command == null || command.getOrderItemId() == null || command.getQty() == null
                || command.getQty() <= 0 || !StringUtils.hasText(command.getExceptionType())
                || !StringUtils.hasText(command.getReason()) || !StringUtils.hasText(command.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单商品、数量、类型、原因和幂等键不能为空");
        }
    }

    private MallLoginUser currentSubject() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser user)
                || (!Objects.equals(user.getSubjectType(), STATION_SUBJECT)
                && !Objects.equals(user.getSubjectType(), LEADER_SUBJECT))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "异常上报仅限自提点或团长主体");
        }
        CurrentUser.requireAccountId();
        return user;
    }

    private void validateOwnershipAndState(final MallLoginUser user, final OrderItemDTO item) {
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (item == null || item.getStationId() == null || item.getDeliveryStationId() == null
                || !Objects.equals(item.getFulfillStatus(), WAIT_PICKUP)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "商品行不属于已到站待自提配送批次");
        }
        if (scope == null || scope.isAllPlatform() || !scope.getStationIds().contains(item.getStationId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "当前主体无权上报该自提点商品异常");
        }
        if (Objects.equals(user.getSubjectType(), STATION_SUBJECT)
                && !Objects.equals(user.getSubjectId(), item.getStationId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能上报其他自提点异常");
        }
        if (Objects.equals(user.getSubjectType(), LEADER_SUBJECT)
                && !scope.getLeaderIds().contains(user.getSubjectId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "团长主体数据范围缺失");
        }
    }

    private long exceptionType(final String value) {
        return switch (value.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "SHORTAGE", "少件" -> 10L;
            case "DAMAGED", "破损" -> 20L;
            case "QUALITY", "质量" -> 30L;
            default -> throw new BusinessException(CommonErrorCode.PARAM_ERROR, "不支持的异常类型");
        };
    }

    private String exceptionTypeLabel(final long type) {
        return type == 10L ? "少件" : type == 20L ? "破损" : "质量异常";
    }

    private long safe(final Long value) {
        return value == null ? 0L : value;
    }
}
