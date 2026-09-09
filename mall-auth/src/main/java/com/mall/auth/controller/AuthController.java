package com.mall.auth.controller;

import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.PasswordLoginVO;
import com.mall.api.auth.vo.RefreshTokenVO;
import com.mall.api.auth.vo.WechatLoginVO;
import com.mall.auth.service.AuthService;
import com.mall.auth.service.WechatLoginService;
import com.mall.common.result.Result;
import com.mall.common.security.LoginTokenCodec;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LoginTokenCodec loginTokenCodec;
    private final WechatLoginService wechatLoginService;

    public AuthController(final AuthService authService, final LoginTokenCodec loginTokenCodec,
            final WechatLoginService wechatLoginService) {
        this.authService = authService;
        this.loginTokenCodec = loginTokenCodec;
        this.wechatLoginService = wechatLoginService;
    }

    @PostMapping("/password-login")
    public Result<LoginDTO> passwordLogin(@Valid @RequestBody final PasswordLoginVO loginVO) {
        return Result.success(authService.passwordLogin(loginVO));
    }

    @PostMapping("/refresh")
    public Result<LoginDTO> refresh(@Valid @RequestBody final RefreshTokenVO refreshTokenVO) {
        return Result.success(authService.refresh(refreshTokenVO));
    }

    @PostMapping("/token/refresh")
    public Result<LoginDTO> refreshToken(@Valid @RequestBody final RefreshTokenVO refreshTokenVO) {
        return refresh(refreshTokenVO);
    }

    @PostMapping("/wechat-login")
    public Result<LoginDTO> wechatLogin(@Valid @RequestBody final WechatLoginVO request) {
        return Result.success(wechatLoginService.login(request));
    }

    @PostMapping("/wechat-mini-program/login")
    public Result<LoginDTO> wechatMiniProgramLogin(@Valid @RequestBody final WechatLoginVO request) {
        return wechatLogin(request);
    }

    @PostMapping("/logout")
    public Result<Boolean> logout(final HttpServletRequest request) {
        final String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new com.mall.common.exception.BusinessException(
                    com.mall.common.result.CommonErrorCode.UNAUTHORIZED, "登录令牌无效或已过期");
        }
        final var token = loginTokenCodec.decode(authorization.substring(7), "access");
        if (token == null) {
            throw new com.mall.common.exception.BusinessException(
                    com.mall.common.result.CommonErrorCode.UNAUTHORIZED, "登录令牌无效或已过期");
        }
        final long ttl = token.getExp() == null ? LoginTokenCodec.DEFAULT_ACCESS_EXPIRES_SECONDS
                : Math.max(1L, token.getExp() - java.time.Instant.now().getEpochSecond());
        loginTokenCodec.revoke(token.getJti(), ttl);
        loginTokenCodec.revokeSession(token.getSessionId(), ttl);
        return Result.success(true);
    }
}
