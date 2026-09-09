package com.mall.api.notify.command;

public interface NotifyMessageCommand {
    boolean markRead(Long messageId);
}
