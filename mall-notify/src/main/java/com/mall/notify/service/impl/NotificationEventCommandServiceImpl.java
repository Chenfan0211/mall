package com.mall.notify.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.common.event.EventEnvelope;
import com.mall.notify.entity.MsgRecord;
import com.mall.notify.mapper.MsgRecordMapper;
import com.mall.notify.service.NotificationEventCommandService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class NotificationEventCommandServiceImpl implements NotificationEventCommandService {

    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "ORDER_CREATED",
            "PAYMENT_SUCCESS",
            "ORDER_PAY_TIMEOUT",
            "SALE_PERIOD_CLOSED",
            "OUTBOUND_COMPLETED",
            "AFTERSALE_APPROVED",
            "ORDER_COMPLETED");

    /** 0/0 表示仅内部事件审计，不是用户、站点或供应商可见消息。 */
    private static final Long RECEIVER_TYPE_SYSTEM = 0L;
    private static final Long SYSTEM_RECEIVER_ID = 0L;
    private static final Long CHANNEL_TYPE_INTERNAL = 0L;
    private static final Long READ_STATUS_READ = 1L;
    private static final Long SEND_STATUS_SUCCESS = 20L;

    private final MsgRecordMapper mapper;

    public NotificationEventCommandServiceImpl(final MsgRecordMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean supports(final String eventType) {
        return eventType != null && SUPPORTED_EVENT_TYPES.contains(eventType);
    }

    @Override
    @Transactional
    public void recordEvent(final EventEnvelope event) {
        validate(event);
        final MsgRecord record = new MsgRecord();
        record.setId(IdWorker.getId());
        record.setMsgNo(idempotencyNumber(event));
        record.setReceiverType(RECEIVER_TYPE_SYSTEM);
        record.setReceiverId(SYSTEM_RECEIVER_ID);
        record.setChannelType(CHANNEL_TYPE_INTERNAL);
        record.setTitle("核心事件 " + event.getEventType());
        record.setContent("内部核心事件审计: eventType=" + event.getEventType()
                + ", bizKey=" + event.getBizKey()
                + ", eventVersion=" + event.getEventVersion()
                + ", msgId=" + event.getMsgId()
                + ", traceId=" + event.getTraceId());
        record.setBizType(event.getEventType());
        record.setBizNo(event.getBizKey());
        record.setReadStatus(READ_STATUS_READ);
        record.setSendStatus(SEND_STATUS_SUCCESS);
        try {
            mapper.insert(record);
        } catch (DuplicateKeyException ignored) {
            // uk_msg_record_no 已存在表示同一业务事件已完成审计，重复投递按幂等成功处理。
        }
    }

    private void validate(final EventEnvelope event) {
        if (event == null) {
            throw new IllegalArgumentException("事件不能为空");
        }
        if (!supports(event.getEventType())) {
            throw new IllegalArgumentException("通知审计不支持事件: " + event.getEventType());
        }
        if (!StringUtils.hasText(event.getBizKey())) {
            throw new IllegalArgumentException("事件业务唯一键不能为空");
        }
        if (event.getEventVersion() == null) {
            throw new IllegalArgumentException("事件版本不能为空");
        }
    }

    private String idempotencyNumber(final EventEnvelope event) {
        final String material = lengthPrefixed(event.getBizKey())
                + lengthPrefixed(event.getEventType())
                + lengthPrefixed(String.valueOf(event.getEventVersion()));
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(material.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256不可用", exception);
        }
    }

    private static String lengthPrefixed(final String value) {
        return value.length() + ":" + value;
    }
}
