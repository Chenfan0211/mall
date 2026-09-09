package com.mall.notify.service; import com.mall.common.page.PageResult; import com.mall.notify.dto.MessageRecordDTO; import java.time.LocalDate;
public interface MessageRecordService { PageResult<MessageRecordDTO> page(long pageNum,long pageSize,String keyword,Long channelType,Long sendStatus,LocalDate startDate,LocalDate endDate); boolean markRead(Long messageId); }
