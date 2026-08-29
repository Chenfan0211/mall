package com.mall.aftersale.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.aftersale.convert.AfterSaleConvert;
import com.mall.aftersale.entity.AfsAfterSale;
import com.mall.aftersale.entity.AfsAfterSaleItem;
import com.mall.aftersale.entity.AfsAuditLog;
import com.mall.aftersale.mapper.AfsAfterSaleItemMapper;
import com.mall.aftersale.mapper.AfsAfterSaleMapper;
import com.mall.aftersale.mapper.AfsAuditLogMapper;
import com.mall.aftersale.service.AfterSaleService;
import com.mall.api.aftersale.dto.AfterSaleAuditLogDTO;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.api.aftersale.vo.AfterSaleQueryVO;
import com.mall.common.domain.BaseEntity;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.MallLoginUser;
import java.util.List;
import java.util.Objects;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class AfterSaleServiceImpl implements AfterSaleService {

    private static final Long AFTER_SALE_WAIT_AUDIT = 10L;
    private static final Long AFTER_SALE_WAIT_RETURN = 20L;
    private static final Long AFTER_SALE_WAIT_REFUND = 30L;
    private static final Long AFTER_SALE_REFUND_SUCCESS = 40L;
    private static final Long AFTER_SALE_REFUND_FAILED = 50L;
    private static final Long AFTER_SALE_REJECTED = 60L;
    private static final Long AFTER_SALE_CANCELLED = 70L;
    private static final Long AUDIT_ACTION_APPROVE = 1L;
    private static final Long AUDIT_ACTION_REJECT = 2L;

    private final AfsAfterSaleMapper afterSaleMapper;
    private final AfsAfterSaleItemMapper afterSaleItemMapper;
    private final AfsAuditLogMapper auditLogMapper;
    private final AfterSaleConvert afterSaleConvert;

    public AfterSaleServiceImpl(
            final AfsAfterSaleMapper afterSaleMapper,
            final AfsAfterSaleItemMapper afterSaleItemMapper,
            final AfsAuditLogMapper auditLogMapper,
            final AfterSaleConvert afterSaleConvert) {
        this.afterSaleMapper = afterSaleMapper;
        this.afterSaleItemMapper = afterSaleItemMapper;
        this.auditLogMapper = auditLogMapper;
        this.afterSaleConvert = afterSaleConvert;
    }

    @Override
    public PageResult<AfterSaleDTO> pageAfterSales(final AfterSaleQueryVO query) {
        final AfterSaleQueryVO safeQuery = query == null ? new AfterSaleQueryVO() : query;
        final LambdaQueryWrapper<AfsAfterSale> wrapper = new LambdaQueryWrapper<AfsAfterSale>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(AfsAfterSale::getAfterSaleNo, safeQuery.getKeyword())
                        .or()
                        .like(AfsAfterSale::getOrderNo, safeQuery.getKeyword()))
                .eq(safeQuery.getOrderId() != null, AfsAfterSale::getOrderId, safeQuery.getOrderId())
                .eq(StringUtils.hasText(safeQuery.getOrderNo()), AfsAfterSale::getOrderNo, safeQuery.getOrderNo())
                .eq(safeQuery.getUserId() != null, AfsAfterSale::getUserId, safeQuery.getUserId())
                .eq(safeQuery.getCityId() != null, AfsAfterSale::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getStationId() != null, AfsAfterSale::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getAfterSaleType() != null, AfsAfterSale::getAfterSaleType,
                        safeQuery.getAfterSaleType())
                .eq(safeQuery.getStatus() != null, AfsAfterSale::getStatus, safeQuery.getStatus())
                .eq(safeQuery.getResponsibilityType() != null, AfsAfterSale::getResponsibilityType,
                        safeQuery.getResponsibilityType())
                .orderByDesc(AfsAfterSale::getId);
        final Page<AfsAfterSale> page = afterSaleMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(afterSaleConvert::toAfterSaleDTO)
                .toList());
    }

    @Override
    public AfterSaleDTO getAfterSale(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID不能为空");
        }
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        return afterSaleConvert.toAfterSaleDTO(afterSale);
    }

    @Override
    public List<AfterSaleAuditLogDTO> listAuditLogs(final Long afterSaleId) {
        if (afterSaleId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID不能为空");
        }
        final LambdaQueryWrapper<AfsAuditLog> wrapper = new LambdaQueryWrapper<AfsAuditLog>()
                .eq(AfsAuditLog::getAfterSaleId, afterSaleId)
                .orderByAsc(AfsAuditLog::getCreateTime)
                .orderByAsc(AfsAuditLog::getId);
        return auditLogMapper.selectList(wrapper).stream()
                .map(afterSaleConvert::toAfterSaleAuditLogDTO)
                .toList();
    }

    @Override
    @Transactional
    public AfterSaleDTO approveAfterSale(final Long id) {
        return auditAfterSale(id, true);
    }

    @Override
    @Transactional
    public AfterSaleDTO rejectAfterSale(final Long id) {
        return auditAfterSale(id, false);
    }

    private AfterSaleDTO auditAfterSale(final Long id, final boolean approve) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID不能为空");
        }
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        final Long currentStatus = afterSale.getStatus();
        if (approve && isApprovedStatus(currentStatus)) {
            return afterSaleConvert.toAfterSaleDTO(afterSale);
        }
        if (!approve && Objects.equals(currentStatus, AFTER_SALE_REJECTED)) {
            return afterSaleConvert.toAfterSaleDTO(afterSale);
        }
        if (!Objects.equals(currentStatus, AFTER_SALE_WAIT_AUDIT)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, approve ? "当前售后状态不能审核通过" : "当前售后状态不能驳回");
        }

        final Long nextStatus = approve ? resolveApprovedStatus(afterSale.getAfterSaleType()) : AFTER_SALE_REJECTED;
        final LocalDateTime now = LocalDateTime.now();
        final List<AfsAfterSaleItem> items = afterSaleItemMapper.selectList(new LambdaQueryWrapper<AfsAfterSaleItem>()
                .eq(AfsAfterSaleItem::getAfterSaleId, id)
                .orderByAsc(AfsAfterSaleItem::getId));
        for (final AfsAfterSaleItem item : items) {
            item.setApprovedQty(approve ? safeQty(item.getApplyQty()) : 0L);
            prepareUpdate(item, now);
            afterSaleItemMapper.updateById(item);
        }
        afterSale.setStatus(nextStatus);
        prepareUpdate(afterSale, now);
        afterSaleMapper.updateById(afterSale);

        final AfsAuditLog auditLog = new AfsAuditLog();
        prepareCreate(auditLog, IdWorker.getId(), now);
        auditLog.setAfterSaleId(afterSale.getId());
        auditLog.setAuditAction(approve ? AUDIT_ACTION_APPROVE : AUDIT_ACTION_REJECT);
        auditLog.setBeforeStatus(currentStatus);
        auditLog.setAfterStatus(nextStatus);
        auditLog.setAuditAccountId(currentAccountId());
        auditLog.setAuditReason(approve ? "审核通过" : "审核驳回");
        auditLogMapper.insert(auditLog);
        return afterSaleConvert.toAfterSaleDTO(afterSale);
    }

    private boolean isApprovedStatus(final Long status) {
        return Objects.equals(status, AFTER_SALE_WAIT_RETURN)
                || Objects.equals(status, AFTER_SALE_WAIT_REFUND)
                || Objects.equals(status, AFTER_SALE_REFUND_SUCCESS)
                || Objects.equals(status, AFTER_SALE_REFUND_FAILED);
    }

    private Long resolveApprovedStatus(final Long afterSaleType) {
        if (Objects.equals(afterSaleType, 1L)) {
            return AFTER_SALE_WAIT_REFUND;
        }
        if (Objects.equals(afterSaleType, 2L)) {
            return AFTER_SALE_WAIT_RETURN;
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "售后类型不支持审核通过");
    }

    private Long currentAccountId() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser loginUser)
                || loginUser.getAccountId() == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "未获取到登录账号");
        }
        return loginUser.getAccountId();
    }

    private Long safeQty(final Long qty) {
        return qty == null ? 0L : qty;
    }

    private void prepareCreate(final BaseEntity entity, final Long id, final LocalDateTime now) {
        entity.setId(id);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(0L);
    }

    private void prepareUpdate(final BaseEntity entity, final LocalDateTime now) {
        entity.setUpdateTime(now);
    }
}
