package com.mall.notify.dto; import java.time.LocalDateTime;
public record MessageRecordDTO(Long id,String msgNo,String templateCode,Long receiverType,Long receiverId,Long channelType,String title,String content,String bizType,String bizNo,Long readStatus,Long sendStatus,String failReason,LocalDateTime createTime){}
