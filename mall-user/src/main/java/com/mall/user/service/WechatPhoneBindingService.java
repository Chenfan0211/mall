package com.mall.user.service;

public interface WechatPhoneBindingService {

    String bind(Long userId, String code);
}
