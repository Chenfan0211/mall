package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.wms.dto.InboundItemDTO;
import com.mall.api.wms.dto.InboundOrderDTO;
import com.mall.api.wms.dto.PutawayTaskDTO;
import com.mall.api.wms.dto.QualityFileDTO;
import com.mall.api.wms.dto.ReceiveRecordDTO;
import com.mall.api.wms.vo.WmsInboundQueryVO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.api.wms.vo.WmsInboundCreateCommand;
import com.mall.api.wms.vo.WmsInboundReceiptCommand;
import com.mall.common.page.PageResult;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.DataScopeContext;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.wms.entity.WmsOperationLog;
import com.mall.wms.mapper.WmsOperationLogMapper;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsInboundItem;
import com.mall.wms.entity.WmsInboundOrder;
import com.mall.wms.entity.WmsPutawayTask;
import com.mall.wms.entity.WmsQualityFile;
import com.mall.wms.entity.WmsReceiveRecord;
import com.mall.wms.mapper.WmsInboundItemMapper;
import com.mall.wms.mapper.WmsInboundOrderMapper;
import com.mall.wms.mapper.WmsPutawayTaskMapper;
import com.mall.wms.mapper.WmsQualityFileMapper;
import com.mall.wms.mapper.WmsReceiveRecordMapper;
import com.mall.wms.service.WmsInboundService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class WmsInboundServiceImpl extends WmsReadSupport implements WmsInboundService {

    private final WmsInboundOrderMapper inboundOrderMapper;
    private final WmsInboundItemMapper inboundItemMapper;
    private final WmsReceiveRecordMapper receiveRecordMapper;
    private final WmsQualityFileMapper qualityFileMapper;
    private final WmsPutawayTaskMapper putawayTaskMapper;
    private final WmsConvert wmsConvert;
    private final WmsSnapshotReadService snapshotReadService;
    private final WmsOperationLogMapper operationLogMapper;
    private final OutboxPublisher outboxPublisher;

    @Autowired
    public WmsInboundServiceImpl(
            final WmsInboundOrderMapper inboundOrderMapper,
            final WmsInboundItemMapper inboundItemMapper,
            final WmsReceiveRecordMapper receiveRecordMapper,
            final WmsQualityFileMapper qualityFileMapper,
            final WmsPutawayTaskMapper putawayTaskMapper,
            final WmsConvert wmsConvert,
            final WmsSnapshotReadService snapshotReadService,
            final WmsOperationLogMapper operationLogMapper,
            final OutboxPublisher outboxPublisher) {
        this.inboundOrderMapper = inboundOrderMapper;
        this.inboundItemMapper = inboundItemMapper;
        this.receiveRecordMapper = receiveRecordMapper;
        this.qualityFileMapper = qualityFileMapper;
        this.putawayTaskMapper = putawayTaskMapper;
        this.wmsConvert = wmsConvert;
        this.snapshotReadService = snapshotReadService;
        this.operationLogMapper = operationLogMapper;
        this.outboxPublisher = outboxPublisher;
    }

    @Override
    public PageResult<InboundOrderDTO> pageInboundOrders(final WmsInboundQueryVO query) {
        final WmsInboundQueryVO safeQuery = safeQuery(query);
        final LocalDateTime createStart = safeQuery.getCreateDate() == null
                ? null
                : safeQuery.getCreateDate().atStartOfDay();
        final LocalDateTime createEnd = createStart == null ? null : createStart.plusDays(1L);
        final LambdaQueryWrapper<WmsInboundOrder> wrapper = new LambdaQueryWrapper<WmsInboundOrder>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(WmsInboundOrder::getInboundNo, safeQuery.getKeyword())
                        .or()
                        .like(WmsInboundOrder::getSourceNo, safeQuery.getKeyword()))
                .eq(safeQuery.getSourceType() != null, WmsInboundOrder::getSourceType, safeQuery.getSourceType())
                .eq(safeQuery.getSupplierId() != null, WmsInboundOrder::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getWarehouseId() != null, WmsInboundOrder::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getStatus() != null, WmsInboundOrder::getStatus, safeQuery.getStatus())
                .ge(createStart != null, WmsInboundOrder::getCreateTime, createStart)
                .lt(createEnd != null, WmsInboundOrder::getCreateTime, createEnd)
                .orderByDesc(WmsInboundOrder::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.INBOUND_ORDER,
                toPage(safeQuery, inboundOrderMapper, wrapper, wmsConvert::toInboundOrderDTO));
    }

    @Override
    public InboundOrderDTO getInboundOrder(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.INBOUND_ORDER,
                getById(id, inboundOrderMapper, wmsConvert::toInboundOrderDTO, "InboundOrder"));
    }

    @Override
    public PageResult<InboundItemDTO> pageInboundItems(final WmsInboundQueryVO query) {
        final WmsInboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsInboundItem> wrapper = new LambdaQueryWrapper<WmsInboundItem>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsInboundItem::getBatchNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getInboundId() != null, WmsInboundItem::getInboundId, safeQuery.getInboundId())
                .eq(safeQuery.getSkuId() != null, WmsInboundItem::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getSupplierId() != null, WmsInboundItem::getSupplierId, safeQuery.getSupplierId())
                .orderByDesc(WmsInboundItem::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.INBOUND_ITEM,
                toPage(safeQuery, inboundItemMapper, wrapper, wmsConvert::toInboundItemDTO));
    }

    @Override
    public InboundItemDTO getInboundItem(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.INBOUND_ITEM,
                getById(id, inboundItemMapper, wmsConvert::toInboundItemDTO, "InboundItem"));
    }

    @Override
    public PageResult<ReceiveRecordDTO> pageReceiveRecords(final WmsInboundQueryVO query) {
        final WmsInboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsReceiveRecord> wrapper = new LambdaQueryWrapper<WmsReceiveRecord>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsReceiveRecord::getReceiveNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getInboundId() != null, WmsReceiveRecord::getInboundId, safeQuery.getInboundId())
                .eq(safeQuery.getInboundItemId() != null, WmsReceiveRecord::getInboundItemId,
                        safeQuery.getInboundItemId())
                .eq(safeQuery.getSkuId() != null, WmsReceiveRecord::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getQualityStatus() != null, WmsReceiveRecord::getQualityStatus,
                        safeQuery.getQualityStatus())
                .orderByDesc(WmsReceiveRecord::getId);
        return toPage(safeQuery, receiveRecordMapper, wrapper, wmsConvert::toReceiveRecordDTO);
    }

    @Override
    public ReceiveRecordDTO getReceiveRecord(final Long id) {
        return getById(id, receiveRecordMapper, wmsConvert::toReceiveRecordDTO, "ReceiveRecord");
    }

    @Override
    public PageResult<QualityFileDTO> pageQualityFiles(final WmsInboundQueryVO query) {
        final WmsInboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsQualityFile> wrapper = new LambdaQueryWrapper<WmsQualityFile>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsQualityFile::getQualityNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getInboundId() != null, WmsQualityFile::getInboundId, safeQuery.getInboundId())
                .eq(safeQuery.getSkuId() != null, WmsQualityFile::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getQualityResult() != null, WmsQualityFile::getQualityResult,
                        safeQuery.getQualityResult())
                .orderByDesc(WmsQualityFile::getId);
        return toPage(safeQuery, qualityFileMapper, wrapper, wmsConvert::toQualityFileDTO);
    }

    @Override
    public QualityFileDTO getQualityFile(final Long id) {
        return getById(id, qualityFileMapper, wmsConvert::toQualityFileDTO, "QualityFile");
    }

    @Override
    public PageResult<PutawayTaskDTO> pagePutawayTasks(final WmsInboundQueryVO query) {
        final WmsInboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsPutawayTask> wrapper = new LambdaQueryWrapper<WmsPutawayTask>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsPutawayTask::getPutawayNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getInboundId() != null, WmsPutawayTask::getInboundId, safeQuery.getInboundId())
                .eq(safeQuery.getSkuId() != null, WmsPutawayTask::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getWarehouseId() != null, WmsPutawayTask::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getStatus() != null, WmsPutawayTask::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsPutawayTask::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.PUTAWAY_TASK,
                toPage(safeQuery, putawayTaskMapper, wrapper, wmsConvert::toPutawayTaskDTO));
    }

    @Override
    public PutawayTaskDTO getPutawayTask(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.PUTAWAY_TASK,
                getById(id, putawayTaskMapper, wmsConvert::toPutawayTaskDTO, "PutawayTask"));
    }

    /** 按商品行提交本次收货增量，支持部分收货和同 SKU 多行。 */
    @Override
    @Transactional
    public InboundOrderDTO receiveInbound(final Long id, final WmsInboundReceiptCommand command) {
        if (command == null || !StringUtils.hasText(command.getIdempotentKey())
                || command.getItems() == null || command.getItems().isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "收货批次和明细不能为空");
        }
        final Long accountId = DataScopeContext.get() == null ? null : DataScopeContext.get().getAccountId();
        if (accountId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未获取到认证操作账号");
        }
        final Set<Long> itemIds = new HashSet<>();
        for (final WmsInboundReceiptCommand.Item requestItem : command.getItems()) {
            if (requestItem == null || requestItem.getInboundItemId() == null
                    || requestItem.getReceivedQty() == null || requestItem.getRejectedQty() == null
                    || requestItem.getDamagedQty() == null || requestItem.getReceivedQty() < 0L
                    || requestItem.getRejectedQty() < 0L || requestItem.getDamagedQty() < 0L
                    || requestItem.getReceivedQty() + requestItem.getRejectedQty()
                            + requestItem.getDamagedQty() <= 0L
                    || !itemIds.add(requestItem.getInboundItemId())) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR, "收货明细无效或重复");
            }
        }
        final WmsInboundOrder inbound = inboundOrderMapper.selectByIdForUpdate(id);
        if (inbound == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "入库单不存在");
        }
        if (!Long.valueOf(20L).equals(inbound.getStatus()) && !Long.valueOf(30L).equals(inbound.getStatus())) {
            if (Long.valueOf(40L).equals(inbound.getStatus())) {
                final boolean sameBatch = command.getItems().stream().allMatch(item ->
                        receiveRecordMapper.selectOne(new LambdaQueryWrapper<WmsReceiveRecord>()
                                .eq(WmsReceiveRecord::getReceiveNo,
                                        command.getIdempotentKey() + "-" + item.getInboundItemId())) != null);
                if (!sameBatch) {
                    throw new BusinessException(CommonErrorCode.CONFLICT, "入库单已完成，不能提交新的收货批次");
                }
                return wmsConvert.toInboundOrderDTO(inbound);
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可收货");
        }
        final LocalDateTime now = LocalDateTime.now();
        final List<Map<String, Object>> eventItems = new ArrayList<>();
        for (final WmsInboundReceiptCommand.Item requestItem : command.getItems()) {
            final String receiveNo = command.getIdempotentKey() + "-" + requestItem.getInboundItemId();
            final WmsReceiveRecord existing = receiveRecordMapper.selectOne(
                    new LambdaQueryWrapper<WmsReceiveRecord>().eq(WmsReceiveRecord::getReceiveNo, receiveNo));
            if (existing != null) {
                continue;
            }
            final WmsInboundItem item = inboundItemMapper.selectByIdForUpdate(requestItem.getInboundItemId());
            if (item == null || !id.equals(item.getInboundId())) {
                throw new BusinessException(CommonErrorCode.NOT_FOUND, "入库明细不存在或不属于当前入库单");
            }
            final long expected = zero(item.getExpectedQty());
            final long previous = zero(item.getReceivedQty()) + zero(item.getRejectedQty()) + zero(item.getDamagedQty());
            final long received = requestItem.getReceivedQty();
            final long rejected = requestItem.getRejectedQty();
            final long damaged = requestItem.getDamagedQty();
            if (previous + received + rejected + damaged > expected) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "累计收货数量超过应收数量");
            }
            item.setReceivedQty(zero(item.getReceivedQty()) + received);
            item.setRejectedQty(zero(item.getRejectedQty()) + rejected);
            item.setDamagedQty(zero(item.getDamagedQty()) + damaged);
            if (StringUtils.hasText(requestItem.getDiffReason())) {
                item.setDiffReason(requestItem.getDiffReason());
            }
            item.setUpdateTime(now);
            inboundItemMapper.updateById(item);

            final WmsReceiveRecord record = new WmsReceiveRecord();
            record.setId(IdWorker.getId());
            record.setReceiveNo(receiveNo);
            record.setInboundId(id);
            record.setInboundItemId(item.getId());
            record.setSkuId(item.getSkuId());
            record.setReceiveQty(received);
            record.setRejectQty(rejected + damaged);
            record.setDiffQty(expected - (previous + received + rejected + damaged));
            record.setReceiveAccountId(accountId);
            record.setQualityStatus(damaged > 0L ? 3L : (rejected > 0L ? 2L : 1L));
            record.setRemark(requestItem.getDiffReason());
            record.setCreateTime(now);
            record.setUpdateTime(now);
            record.setDeleted(0L);
            receiveRecordMapper.insert(record);

            final Map<String, Object> eventItem = new LinkedHashMap<>();
            eventItem.put("inboundItemId", item.getId());
            eventItem.put("deliveryItemId", item.getDeliveryItemId());
            eventItem.put("purchaseItemId", item.getPurchaseItemId());
            eventItem.put("skuId", item.getSkuId());
            eventItem.put("receivedQty", received);
            eventItem.put("rejectedQty", rejected);
            eventItem.put("damagedQty", damaged);
            eventItem.put("diffReason", requestItem.getDiffReason());
            eventItems.add(eventItem);
        }
        if (eventItems.isEmpty()) {
            return wmsConvert.toInboundOrderDTO(inbound);
        }
        final List<WmsInboundItem> allItems = inboundItemMapper.selectList(
                new LambdaQueryWrapper<WmsInboundItem>().eq(WmsInboundItem::getInboundId, id));
        final boolean complete = !allItems.isEmpty() && allItems.stream()
                .allMatch(item -> zero(item.getReceivedQty()) + zero(item.getRejectedQty()) + zero(item.getDamagedQty())
                        >= zero(item.getExpectedQty()));
        final long nextStatus = complete ? 40L : 30L;
        final long before = zero(inbound.getStatus());
        inbound.setStatus(nextStatus);
        inbound.setReceiveAccountId(accountId);
        inbound.setReceiveTime(now);
        inbound.setUpdateTime(now);
        inboundOrderMapper.updateById(inbound);
        final WmsCommandVO logCommand = new WmsCommandVO();
        logCommand.setIdempotentKey(command.getIdempotentKey());
        writeOperationLog(inbound.getWarehouseId(), logCommand, "INBOUND_ORDER", inbound.getInboundNo(), before,
                nextStatus, "RECEIVE_INBOUND_ITEM");
        publishInboundReceived(inbound, logCommand, eventItems);
        return wmsConvert.toInboundOrderDTO(inbound);
    }

    private void publishInboundReceived(final WmsInboundOrder inbound, final WmsCommandVO command,
            final List<Map<String, Object>> items) {
        if (outboxPublisher == null) {
            throw new IllegalStateException("WMS 收货必须配置 OutboxPublisher");
        }
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("inboundId", inbound.getId());
        payload.put("deliveryId", inbound.getDeliveryId());
        payload.put("purchaseId", inbound.getPurchaseId());
        payload.put("warehouseId", inbound.getWarehouseId());
        payload.put("items", items);
        outboxPublisher.enqueue(new EventEnvelope(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
                "INBOUND-" + inbound.getId() + ":" + command.getIdempotentKey(), "INBOUND_RECEIVED", 1,
                LocalDateTime.now(), payload));
    }

    @Override
    @Transactional
    public InboundOrderDTO createInboundForDelivery(final WmsInboundCreateCommand command) {
        if (command == null || command.getDeliveryId() == null || command.getPurchaseId() == null
                || command.getSupplierId() == null || command.getWarehouseId() == null
                || !StringUtils.hasText(command.getSourceNo()) || !StringUtils.hasText(command.getIdempotentKey())
                || command.getItems() == null || command.getItems().isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "入库单命令参数不完整");
        }
        final WmsInboundOrder existing = inboundOrderMapper.selectOne(new LambdaQueryWrapper<WmsInboundOrder>()
                .eq(WmsInboundOrder::getDeliveryId, command.getDeliveryId())
                .eq(WmsInboundOrder::getDeleted, 0L));
        if (existing != null) {
            return wmsConvert.toInboundOrderDTO(existing);
        }
        final long inboundId = IdWorker.getId();
        final WmsInboundOrder inbound = new WmsInboundOrder();
        inbound.setId(inboundId);
        inbound.setInboundNo("INB-DEL-" + command.getDeliveryId());
        inbound.setSourceType(30L);
        inbound.setSourceNo(command.getSourceNo());
        inbound.setPurchaseId(command.getPurchaseId());
        inbound.setDeliveryId(command.getDeliveryId());
        inbound.setSupplierId(command.getSupplierId());
        inbound.setWarehouseId(command.getWarehouseId());
        inbound.setStatus(20L);
        inbound.setCreateTime(LocalDateTime.now());
        inbound.setUpdateTime(LocalDateTime.now());
        inbound.setDeleted(0L);
        inboundOrderMapper.insert(inbound);
        for (final WmsInboundCreateCommand.Item source : command.getItems()) {
            if (source == null || source.getSkuId() == null || source.getExpectedQty() == null
                    || source.getExpectedQty() <= 0) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR, "入库明细数量必须大于0");
            }
            final WmsInboundItem item = new WmsInboundItem();
            item.setId(IdWorker.getId());
            item.setInboundId(inboundId);
            item.setSkuId(source.getSkuId());
            item.setDeliveryItemId(source.getDeliveryItemId());
            item.setPurchaseItemId(source.getPurchaseItemId());
            item.setSupplierId(command.getSupplierId());
            item.setExpectedQty(source.getExpectedQty());
            item.setReceivedQty(0L);
            item.setRejectedQty(0L);
            item.setCreateTime(LocalDateTime.now());
            item.setUpdateTime(LocalDateTime.now());
            item.setDeleted(0L);
            inboundItemMapper.insert(item);
        }
        return wmsConvert.toInboundOrderDTO(inbound);
    }

    @Override
    @Transactional
    public PutawayTaskDTO confirmPutaway(final Long id, final WmsCommandVO command) {
        final Long accountId = requireCommand(command);
        final WmsPutawayTask task = putawayTaskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "上架任务不存在");
        }
        if (Long.valueOf(30L).equals(task.getStatus())) {
            return wmsConvert.toPutawayTaskDTO(task);
        }
        if (!Long.valueOf(10L).equals(task.getStatus()) && !Long.valueOf(20L).equals(task.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可确认上架");
        }
        final WmsInboundOrder inbound = inboundOrderMapper.selectById(task.getInboundId());
        if (inbound == null || (inbound.getStatus() == null || inbound.getStatus() < 40L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "入库尚未完成收货，不能上架");
        }
        final long planned = zero(task.getPutawayQty());
        final long actual = command.getActualQty() == null ? planned : command.getActualQty();
        if (actual < 0L || actual != planned) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "实际上架数量必须等于计划数量，差异请先走异常处理");
        }
        final LocalDateTime now = LocalDateTime.now();
        final long before = zero(task.getStatus());
        task.setActualQty(actual);
        task.setStatus(30L);
        task.setAssignAccountId(accountId);
        task.setCompleteTime(now);
        putawayTaskMapper.updateById(task);
        final List<WmsPutawayTask> tasks = putawayTaskMapper.selectList(
                new LambdaQueryWrapper<WmsPutawayTask>().eq(WmsPutawayTask::getInboundId, task.getInboundId()));
        if (!tasks.isEmpty() && tasks.stream().allMatch(row -> Long.valueOf(30L).equals(row.getStatus()))) {
            inbound.setStatus(60L);
            inboundOrderMapper.updateById(inbound);
        }
        writeOperationLog(task.getWarehouseId(), command, "PUTAWAY_TASK", task.getPutawayNo(), before, 30L,
                "CONFIRM_PUTAWAY");
        return wmsConvert.toPutawayTaskDTO(task);
    }

    private Long requireCommand(final WmsCommandVO command) {
        if (command == null || !StringUtils.hasText(command.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "幂等键不能为空");
        }
        final Long authenticatedAccountId = DataScopeContext.get() == null ? null : DataScopeContext.get().getAccountId();
        if (authenticatedAccountId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未获取到认证操作账号");
        }
        return authenticatedAccountId;
    }

    private void writeOperationLog(final Long warehouseId, final WmsCommandVO command, final String bizType,
            final String bizNo, final long before, final long after, final String action) {
        final WmsOperationLog log = new WmsOperationLog();
        log.setId(IdWorker.getId());
        log.setLogNo("WMS" + IdWorker.getIdStr());
        log.setWarehouseId(warehouseId);
        log.setAccountId(requireCommand(command));
        log.setRoleCode("warehouse");
        log.setModuleCode("wms");
        log.setActionCode(action);
        log.setBizType(bizType);
        log.setBizNo(bizNo);
        log.setBeforeStatus(before);
        log.setAfterStatus(after);
        log.setReason("幂等键:" + command.getIdempotentKey());
        log.setResultStatus(1L);
        operationLogMapper.insert(log);
    }

    private long zero(final Long value) {
        return value == null ? 0L : value;
    }

    private WmsInboundQueryVO safeQuery(final WmsInboundQueryVO query) {
        return query == null ? new WmsInboundQueryVO() : query;
    }
}
