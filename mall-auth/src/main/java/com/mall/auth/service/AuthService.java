package com.mall.auth.service;

import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.PasswordLoginVO;
import com.mall.api.auth.vo.RefreshTokenVO;
import com.mall.system.entity.SysAccount;

public interface AuthService {

    LoginDTO passwordLogin(PasswordLoginVO loginVO);

    LoginDTO refresh(RefreshTokenVO refreshTokenVO);

    LoginDTO loginAccount(SysAccount account, String portalCode);
}
