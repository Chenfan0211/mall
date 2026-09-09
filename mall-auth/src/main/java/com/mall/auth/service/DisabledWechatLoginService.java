package com.mall.auth.service;

import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.WechatLoginVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;

/** 未配置微信 AppID/secret 时的明确失败适配器，禁止伪造用户会话。 */
@Service
@Profile("!prod & !sandbox")
public class DisabledWechatLoginService implements WechatLoginService {
    @Override
    public LoginDTO login(final WechatLoginVO request) {
        throw new BusinessException(CommonErrorCode.CONFLICT, "微信小程序登录渠道未配置");
    }
}
