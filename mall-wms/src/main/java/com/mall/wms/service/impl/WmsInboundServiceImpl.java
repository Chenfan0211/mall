package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.wms.dto.InboundItemDTO;
import com.mall.api.wms.dto.InboundOrderDTO;
import com.mall.api.wms.dto.PutawayTaskDTO;
import com.mall.api.wms.dto.QualityFileDTO;
import com.mall.api.wms.dto.ReceiveRecordDTO;
import com.mall.api.wms.vo.WmsInboundQueryVO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.page.PageResult;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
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
import org.springframework.stereotype.Service;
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

    public WmsInboundServiceImpl(
            final WmsInboundOrderMapper inboundOrderMapper,
            final WmsInboundItemMapper inboundItemMapper,
            final WmsReceiveRecordMapper receiveRecordMapper,
            final WmsQualityFileMapper qualityFileMapper,
            final WmsPutawayTaskMapper putawayTaskMapper,
            final WmsConvert wmsConvert,
            final WmsSnapshotReadService snapshotReadService,
            final WmsOperationLogMapper operationLogMapper) {
        this.inboundOrderMapper = inboundOrderMapper;
        this.inboundItemMapper = inboundItemMapper;
        this.receiveRecordMapper = receiveRecordMapper;
        this.qualityFileMapper = qualityFileMapper;
        this.putawayTaskMapper = putawayTaskMapper;
        this.wmsConvert = wmsConvert;
        this.snapshotReadService = snapshotReadService;
        this.operationLogMapper = operationLogMapper;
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

    @Override
    @Transactional
    public InboundOrderDTO receiveInbound(final Long id, final WmsCommandVO command) {
        requireCommand(command);
        final WmsInboundOrder inbound = inboundOrderMapper.selectById(id);
        if (inbound == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "入库单不存在");
        }
        if (Long.valueOf(40L).equals(inbound.getStatus()) || Long.valueOf(50L).equals(inbound.getStatus())
                || Long.valueOf(60L).equals(inbound.getStatus())) {
            return wmsConvert.toInboundOrderDTO(inbound);
        }
        if (!Long.valueOf(20L).equals(inbound.getStatus()) && !Long.valueOf(30L).equals(inbound.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可收货");
        }
        final List<WmsInboundItem> items = inboundItemMapper.selectList(
                new LambdaQueryWrapper<WmsInboundItem>().eq(WmsInboundItem::getInboundId, id));
        if (items.isEmpty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "入库单没有收货明细");
        }
        final long totalExpected = items.stream().mapToLong(item -> zero(item.getExpectedQty())).sum();
        final long totalReceived = command.getActualQty() == null ? totalExpected : command.getActualQty();
        if (totalReceived < 0L || totalReceived > totalExpected) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "实收数量超出应收范围");
        }
        long remaining = totalReceived;
        final LocalDateTime now = LocalDateTime.now();
        for (WmsInboundItem item : items) {
            final long expected = zero(item.getExpectedQty());
            final long received = Math.min(expected, remaining);
            remaining -= received;
            item.setReceivedQty(received);
            item.setRejectedQty(expected - received);
            if (expected != received) {
                item.setDiffReason("实收与应收不一致");
            }
            inboundItemMapper.updateById(item);
            final String receiveNo = command.getIdempotentKey() + "-" + item.getId();
            final WmsReceiveRecord existing = receiveRecordMapper.selectOne(
                    new LambdaQueryWrapper<WmsReceiveRecord>().eq(WmsReceiveRecord::getReceiveNo, receiveNo));
            if (existing == null) {
                final WmsReceiveRecord record = new WmsReceiveRecord();
                record.setId(IdWorker.getId());
                record.setReceiveNo(receiveNo);
                record.setInboundId(id);
                record.setInboundItemId(item.getId());
                record.setSkuId(item.getSkuId());
                record.setReceiveQty(received);
                record.setRejectQty(expected - received);
                record.setDiffQty(expected - received);
                record.setReceiveAccountId(command.getAccountId());
                record.setQualityStatus(received == expected ? 1L : (received == 0L ? 3L : 2L));
                record.setRemark("命令收货");
                record.setCreateTime(now);
                record.setUpdateTime(now);
                record.setDeleted(0L);
                receiveRecordMapper.insert(record);
            }
        }
        final long before = zero(inbound.getStatus());
        inbound.setStatus(40L);
        inbound.setReceiveAccountId(command.getAccountId());
        inbound.setReceiveTime(now);
        inboundOrderMapper.updateById(inbound);
        writeOperationLog(inbound.getWarehouseId(), command, "INBOUND_ORDER", inbound.getInboundNo(), before, 40L,
                "RECEIVE_INBOUND");
        return wmsConvert.toInboundOrderDTO(inbound);
    }

    @Override
    @Transactional
    public PutawayTaskDTO confirmPutaway(final Long id, final WmsCommandVO command) {
        requireCommand(command);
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
        if (actual < 0L || actual > planned) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "实际上架数量超出计划数量");
        }
        final LocalDateTime now = LocalDateTime.now();
        final long before = zero(task.getStatus());
        task.setActualQty(actual);
        task.setStatus(30L);
        task.setAssignAccountId(command.getAccountId());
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

    private void requireCommand(final WmsCommandVO command) {
        if (command == null || command.getAccountId() == null || !StringUtils.hasText(command.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "操作账号和幂等键不能为空");
        }
    }

    private void writeOperationLog(final Long warehouseId, final WmsCommandVO command, final String bizType,
            final String bizNo, final long before, final long after, final String action) {
        final WmsOperationLog log = new WmsOperationLog();
        log.setId(IdWorker.getId());
        log.setLogNo("WMS" + IdWorker.getIdStr());
        log.setWarehouseId(warehouseId);
        log.setAccountId(command.getAccountId());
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
