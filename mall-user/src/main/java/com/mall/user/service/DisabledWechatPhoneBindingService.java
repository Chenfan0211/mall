package com.mall.user.service;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;

/** 未配置微信解密凭证时明确拒绝，避免把客户端 code 当作手机号写入用户资料。 */
@Service
@Profile("!prod")
public class DisabledWechatPhoneBindingService implements WechatPhoneBindingService {

    @Override
    public String bind(final Long userId, final String code) {
        throw new BusinessException(CommonErrorCode.CONFLICT, "微信手机号绑定渠道未配置");
    }
}
