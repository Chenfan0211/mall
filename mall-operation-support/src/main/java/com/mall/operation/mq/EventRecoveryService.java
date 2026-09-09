package com.mall.operation.mq;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxEvent;
import com.mall.common.event.OutboxEventMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventRecoveryService {

    public record RecoveryResult(boolean success, String beforeStatus, String afterStatus, String message) {
    }

    private static final String DEAD_LETTER = "DEAD_LETTER";
    private static final String PROCESSING = "PROCESSING";
    private static final Duration RECOVERY_LEASE = Duration.ofMinutes(5);
    private final OutboxEventMapper outboxMapper;
    private final EventConsumeRecordMapper consumeMapper;
    private final EventRecoveryAuditMapper auditMapper;
    private final CoreEventDispatchService dispatchService;
    private final ObjectMapper objectMapper;

    public EventRecoveryService(final OutboxEventMapper outboxMapper,
            final EventConsumeRecordMapper consumeMapper,
            final EventRecoveryAuditMapper auditMapper,
            final CoreEventDispatchService dispatchService,
            final ObjectMapper objectMapper) {
        this.outboxMapper = outboxMapper;
        this.consumeMapper = consumeMapper;
        this.auditMapper = auditMapper;
        this.dispatchService = dispatchService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RecoveryResult recoverOutbox(final Long id, final String reason,
            final Long operatorId, final String operatorName) {
        final OutboxEvent event = outboxMapper.selectById(id);
        if (event == null) {
            return new RecoveryResult(false, null, null, "Outbox 事件不存在");
        }
        if (!DEAD_LETTER.equals(event.getStatus())) {
            auditOutbox(event, event.getStatus(), event.getStatus(), "REJECTED",
                    operatorId, operatorName, reason, "仅死信事件允许恢复");
            return new RecoveryResult(false, event.getStatus(), event.getStatus(), "仅死信事件允许恢复");
        }
        final LocalDateTime now = LocalDateTime.now();
        if (outboxMapper.recoverDeadLetter(event.getProducerService(), id, now) != 1) {
            auditOutbox(event, DEAD_LETTER, DEAD_LETTER, "REJECTED",
                    operatorId, operatorName, reason, "事件状态已变化");
            return new RecoveryResult(false, DEAD_LETTER, DEAD_LETTER, "事件状态已变化");
        }
        auditOutbox(event, DEAD_LETTER, "PENDING", "SUCCESS",
                operatorId, operatorName, reason, null);
        return new RecoveryResult(true, DEAD_LETTER, "PENDING", "Outbox 事件已进入待发布队列");
    }

    @Transactional
    public RecoveryResult recoverConsume(final Long id, final String reason,
            final Long operatorId, final String operatorName) {
        final EventConsumeRecord record = consumeMapper.selectById(id);
        if (record == null) {
            return new RecoveryResult(false, null, null, "消费记录不存在");
        }
        final LocalDateTime claimedAt = LocalDateTime.now();
        if (!isRecoverable(record, claimedAt)) {
            auditConsume(record, record.getStatus(), record.getStatus(), "REJECTED",
                    operatorId, operatorName, reason, "仅消费死信或租约已过期的处理中记录允许恢复");
            return new RecoveryResult(false, record.getStatus(), record.getStatus(),
                    "仅消费死信或租约已过期的处理中记录允许恢复");
        }
        final String beforeStatus = record.getStatus();
        final EventEnvelope event;
        try {
            event = objectMapper.readValue(record.getPayloadJson(), EventEnvelope.class);
        } catch (final JsonProcessingException | IllegalArgumentException ex) {
            auditConsume(record, beforeStatus, beforeStatus, "FAILED",
                    operatorId, operatorName, reason, "事件载荷不可恢复: " + ex.getMessage());
            return new RecoveryResult(false, beforeStatus, beforeStatus, "事件载荷不可恢复");
        }
        final String leaseOwner = UUID.randomUUID().toString();
        if (consumeMapper.claimRecovery(id, leaseOwner, claimedAt.plus(RECOVERY_LEASE), claimedAt) != 1) {
            auditConsume(record, beforeStatus, beforeStatus, "REJECTED",
                    operatorId, operatorName, reason, "消费记录状态已变化");
            return new RecoveryResult(false, beforeStatus, beforeStatus, "消费记录状态已变化");
        }
        try {
            dispatchService.handle(event);
            final LocalDateTime completedAt = LocalDateTime.now();
            if (consumeMapper.markRecoverySuccess(id, leaseOwner, completedAt) != 1) {
                consumeMapper.restoreDeadLetter(id, leaseOwner, "恢复结果落库冲突", completedAt);
                auditConsume(record, beforeStatus, PROCESSING, "FAILED",
                        operatorId, operatorName, reason, "恢复结果落库冲突");
                return new RecoveryResult(false, beforeStatus, PROCESSING, "恢复结果落库冲突");
            }
            auditConsume(record, beforeStatus, "SUCCESS", "SUCCESS",
                    operatorId, operatorName, reason, null);
            return new RecoveryResult(true, beforeStatus, "SUCCESS", "消费事件已通过原领域命令恢复");
        } catch (final RuntimeException ex) {
            consumeMapper.restoreDeadLetter(id, leaseOwner, limit(ex.getMessage()), LocalDateTime.now());
            auditConsume(record, beforeStatus, DEAD_LETTER, "FAILED",
                    operatorId, operatorName, reason, limit(ex.getMessage()));
            return new RecoveryResult(false, beforeStatus, DEAD_LETTER, "原领域命令执行失败");
        }
    }

    private static boolean isRecoverable(final EventConsumeRecord record, final LocalDateTime now) {
        if (DEAD_LETTER.equals(record.getStatus())) {
            return true;
        }
        return PROCESSING.equals(record.getStatus())
                && (record.getLeaseUntil() == null || !record.getLeaseUntil().isAfter(now));
    }

    private void auditOutbox(final OutboxEvent event, final String beforeStatus,
            final String afterStatus, final String result, final Long operatorId,
            final String operatorName, final String reason, final String failReason) {
        final EventRecoveryAudit audit = baseAudit("OUTBOX", event.getId(), null,
                event.getMsgId(), event.getBizKey(), event.getEventType(), event.getEventVersion(),
                beforeStatus, afterStatus, result, operatorId, operatorName, reason, failReason);
        auditMapper.insert(audit);
    }

    private void auditConsume(final EventConsumeRecord record, final String beforeStatus,
            final String afterStatus, final String result, final Long operatorId,
            final String operatorName, final String reason, final String failReason) {
        final EventRecoveryAudit audit = baseAudit("CONSUME", record.getId(), record.getConsumerGroup(),
                record.getMsgId(), record.getBizKey(), record.getEventType(), record.getEventVersion(),
                beforeStatus, afterStatus, result, operatorId, operatorName, reason, failReason);
        auditMapper.insert(audit);
    }

    private static EventRecoveryAudit baseAudit(final String recoveryType, final Long eventId,
            final String consumerGroup, final String msgId, final String bizKey,
            final String eventType, final Integer eventVersion, final String beforeStatus,
            final String afterStatus, final String result, final Long operatorId,
            final String operatorName, final String reason, final String failReason) {
        final EventRecoveryAudit audit = new EventRecoveryAudit();
        audit.setRecoveryType(recoveryType);
        audit.setEventId(eventId);
        audit.setConsumerGroup(consumerGroup);
        audit.setMsgId(msgId);
        audit.setBizKey(bizKey);
        audit.setEventType(eventType);
        audit.setEventVersion(eventVersion);
        audit.setBeforeStatus(beforeStatus);
        audit.setAfterStatus(afterStatus);
        audit.setResult(result);
        audit.setOperatorId(operatorId);
        audit.setOperatorName(operatorName);
        audit.setReason(reason);
        audit.setFailReason(failReason);
        audit.setCreateTime(LocalDateTime.now());
        return audit;
    }

    private static String limit(final String message) {
        if (message == null) {
            return "未知异常";
        }
        return message.length() <= 500 ? message : message.substring(0, 500);
    }
}
