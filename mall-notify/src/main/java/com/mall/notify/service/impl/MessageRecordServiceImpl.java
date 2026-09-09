package com.mall.notify.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.CurrentUser;
import com.mall.common.security.MallLoginUser;
import com.mall.notify.dto.MessageRecordDTO;
import com.mall.notify.entity.MsgRecord;
import com.mall.notify.mapper.MsgRecordMapper;
import com.mall.notify.service.MessageRecordService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class MessageRecordServiceImpl implements MessageRecordService {
    private static final Long UNREAD = 0L;
    private static final Long READ = 1L;
    private final MsgRecordMapper mapper;

    public MessageRecordServiceImpl(final MsgRecordMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<MessageRecordDTO> page(final long pageNum, final long pageSize, final String keyword,
            final Long channelType, final Long sendStatus, final LocalDate startDate, final LocalDate endDate) {
        final var wrapper = new LambdaQueryWrapper<MsgRecord>()
                .eq(channelType != null, MsgRecord::getChannelType, channelType)
                .eq(sendStatus != null, MsgRecord::getSendStatus, sendStatus)
                .ge(startDate != null, MsgRecord::getCreateTime, startDate == null ? null : startDate.atStartOfDay())
                .lt(endDate != null, MsgRecord::getCreateTime,
                        endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                .and(StringUtils.hasText(keyword), query -> query.like(MsgRecord::getMsgNo, keyword)
                        .or().like(MsgRecord::getTitle, keyword).or().like(MsgRecord::getBizNo, keyword))
                .orderByDesc(MsgRecord::getCreateTime);
        final var page = mapper.selectPage(Page.of(Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toDto).toList());
    }

    @Override
    @Transactional
    public boolean markRead(final Long messageId) {
        if (messageId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "消息ID不能为空");
        }
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser user)
                || user.getSubjectType() == null || user.getSubjectId() == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "未获取到消息接收主体");
        }
        CurrentUser.requireAccountId();
        final MsgRecord row = mapper.selectById(messageId);
        if (row == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "消息不存在");
        }
        if (!Objects.equals(row.getReceiverType(), user.getSubjectType())
                || !Objects.equals(row.getReceiverId(), user.getSubjectId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能操作其他主体消息");
        }
        if (Objects.equals(row.getReadStatus(), READ)) {
            return true;
        }
        final int updated = mapper.update(null, new LambdaUpdateWrapper<MsgRecord>()
                .eq(MsgRecord::getId, messageId)
                .eq(MsgRecord::getReceiverType, user.getSubjectType())
                .eq(MsgRecord::getReceiverId, user.getSubjectId())
                .eq(MsgRecord::getReadStatus, UNREAD)
                .set(MsgRecord::getReadStatus, READ)
                .set(MsgRecord::getUpdateTime, LocalDateTime.now()));
        if (updated != 1) {
            final MsgRecord concurrent = mapper.selectById(messageId);
            if (concurrent == null || !Objects.equals(concurrent.getReadStatus(), READ)) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "消息已读状态变更失败");
            }
        }
        return true;
    }

    private MessageRecordDTO toDto(final MsgRecord row) {
        return new MessageRecordDTO(row.getId(), row.getMsgNo(), row.getTemplateCode(), row.getReceiverType(),
                row.getReceiverId(), row.getChannelType(), row.getTitle(), row.getContent(), row.getBizType(),
                row.getBizNo(), row.getReadStatus(), row.getSendStatus(), row.getFailReason(), row.getCreateTime());
    }
}
