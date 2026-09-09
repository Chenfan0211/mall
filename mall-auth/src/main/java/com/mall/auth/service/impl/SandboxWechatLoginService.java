package com.mall.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.WechatLoginVO;
import com.mall.auth.config.SandboxWechatLoginProperties;
import com.mall.auth.entity.WechatIdentity;
import com.mall.auth.service.AuthService;
import com.mall.auth.service.WechatLoginService;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.system.entity.SysAccount;
import com.mall.system.service.AccountService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 仅 Sandbox 环境的假微信登录：code 只能是服务端配置的别名。 */
@Service
@Profile("sandbox")
public class SandboxWechatLoginService implements WechatLoginService {

    private static final String SANDBOX_APP_ID = "sandbox-mini-app";
    private static final String SANDBOX_OPEN_ID_PREFIX = "sandbox:";
    private static final Long USER_SUBJECT_TYPE = 6L;
    private static final String USER_PORTAL_CODE = "user-h5";

    private final BaseMapper<WechatIdentity> identityMapper;
    private final AccountService accountService;
    private final AuthService authService;
    private final Map<String, String> aliases;

    public SandboxWechatLoginService(final BaseMapper<WechatIdentity> identityMapper,
            final AccountService accountService, final AuthService authService,
            final Map<String, String> aliases) {
        this.identityMapper = identityMapper;
        this.accountService = accountService;
        this.authService = authService;
        this.aliases = aliases == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(aliases));
    }

    @Autowired
    public SandboxWechatLoginService(final BaseMapper<WechatIdentity> identityMapper,
            final AccountService accountService, final AuthService authService,
            final SandboxWechatLoginProperties properties) {
        this(identityMapper, accountService, authService, properties.getAliases());
    }

    @Override
    public LoginDTO login(final WechatLoginVO request) {
        final String accountNo = request == null ? null : aliases.get(request.getCode());
        if (!StringUtils.hasText(accountNo)) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "Sandbox 微信登录别名无效");
        }
        if (StringUtils.hasText(request.getAppId()) && !SANDBOX_APP_ID.equals(request.getAppId())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "Sandbox 微信 AppID 不匹配");
        }
        final WechatIdentity identity = identityMapper.selectOne(new LambdaQueryWrapper<WechatIdentity>()
                .eq(WechatIdentity::getAppId, SANDBOX_APP_ID)
                .eq(WechatIdentity::getOpenId, SANDBOX_OPEN_ID_PREFIX + accountNo));
        if (identity == null || identity.getUserId() == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "Sandbox 用户身份未预置");
        }
        final SysAccount account = accountService.findEnabledAccountForSubject(USER_SUBJECT_TYPE,
                identity.getUserId(), USER_PORTAL_CODE);
        if (!USER_SUBJECT_TYPE.equals(account.getSubjectType())
                || !identity.getUserId().equals(account.getSubjectId())
                || !accountNo.equals(account.getAccountNo())
                || !USER_PORTAL_CODE.equals(account.getLoginPortalCode())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "Sandbox 仅允许 C 端用户登录");
        }
        final LoginDTO result = authService.loginAccount(account, USER_PORTAL_CODE);
        result.setEnvironmentMode("SANDBOX");
        return result;
    }
}
