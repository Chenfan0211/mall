package com.mall.auth.service;

import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.WechatLoginVO;

public interface WechatLoginService {
    LoginDTO login(WechatLoginVO request);
}
