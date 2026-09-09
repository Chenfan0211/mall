package com.mall.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.system.entity.SysOperationLog;
import com.mall.system.mapper.SysOperationLogMapper;
import com.mall.system.service.OperationAuditService;
import java.time.LocalDateTime;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class OperationAuditServiceImpl implements OperationAuditService {

    private final SysOperationLogMapper mapper;
    private final ObjectMapper objectMapper;

    public OperationAuditServiceImpl(final SysOperationLogMapper mapper, final ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void record(final EventEnvelope event, final String environmentMode) {
        if (event == null || !"OPERATION_AUDIT".equals(event.getEventType())
                || !StringUtils.hasText(event.getMsgId())) {
            throw new IllegalArgumentException("操作审计事件格式错误");
        }
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        final SysOperationLog row = new SysOperationLog();
        row.setId(IdWorker.getId());
        row.setLogNo(limit(event.getMsgId(), 64));
        row.setAccountId(longValue(payload, "accountId"));
        row.setSubjectType(longValue(payload, "subjectType"));
        row.setSubjectId(longValue(payload, "subjectId"));
        row.setPortalCode(text(payload, "portalCode", 64));
        row.setAuthority(text(payload, "authority", 128));
        row.setModuleCode(moduleCode(row.getAuthority()));
        row.setActionCode(actionCode(row.getAuthority()));
        row.setActionName(text(payload, "reason", 128));
        row.setDataScopeJson(json(payload.get("dataScope")));
        row.setIdempotentKey(text(payload, "idempotentKey", 128));
        row.setBizType(text(payload, "bizType", 64));
        row.setBizNo(text(payload, "bizNo", 128));
        row.setBeforeStatus(text(payload, "beforeStatus", 64));
        row.setAfterStatus(text(payload, "afterStatus", 64));
        row.setReason(text(payload, "reason", 500));
        row.setResultStatus("SUCCESS".equalsIgnoreCase(text(payload, "result", 16)) ? 1L : 0L);
        row.setFailReason(text(payload, "failReason", 500));
        row.setIp(text(payload, "ip", 64));
        row.setTraceId(StringUtils.hasText(event.getTraceId()) ? limit(event.getTraceId(), 64)
                : text(payload, "traceId", 64));
        row.setEnvironmentMode(limit(environmentMode, 32));
        final LocalDateTime now = event.getOccurredAt() == null ? LocalDateTime.now() : event.getOccurredAt();
        row.setCreateTime(now);
        row.setUpdateTime(now);
        row.setDeleted(0L);
        try {
            mapper.insert(row);
        } catch (final DuplicateKeyException replay) {
            // log_no is the event message id; a redelivered audit event is already durable.
        }
    }

    private Long longValue(final JsonNode payload, final String field) {
        final JsonNode value = payload.get(field);
        return value == null || !value.canConvertToLong() ? null : value.longValue();
    }

    private String text(final JsonNode payload, final String field, final int maxLength) {
        final JsonNode value = payload.get(field);
        return value == null || value.isNull() ? null : limit(value.asText(), maxLength);
    }

    private String json(final JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (final JsonProcessingException ex) {
            throw new IllegalArgumentException("审计数据范围无法序列化", ex);
        }
    }

    private String moduleCode(final String authority) {
        if (!StringUtils.hasText(authority)) return null;
        final int split = authority.lastIndexOf(':');
        return split < 0 ? authority : authority.substring(0, split);
    }

    private String actionCode(final String authority) {
        if (!StringUtils.hasText(authority)) return null;
        final int split = authority.lastIndexOf(':');
        return split < 0 ? authority : authority.substring(split + 1);
    }

    private String limit(final String value, final int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
