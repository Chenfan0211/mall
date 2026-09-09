package com.mall.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.WechatLoginVO;
import com.mall.auth.config.WechatLoginConfig;
import com.mall.auth.entity.WechatIdentity;
import com.mall.auth.integration.WechatCode2SessionClient;
import com.mall.auth.integration.WechatCode2SessionResult;
import com.mall.auth.service.AuthService;
import com.mall.auth.service.WechatLoginService;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.system.entity.SysAccount;
import com.mall.system.service.AccountService;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Profile("prod")
@Transactional
public class WechatLoginServiceImpl implements WechatLoginService {
    private static final Long USER_SUBJECT_TYPE = 6L;

    private final WechatCode2SessionClient code2SessionClient;
    private final BaseMapper<WechatIdentity> identityMapper;
    private final AccountService accountService;
    private final AuthService authService;
    private final String appId;
    private final String appSecret;
    private final String portalCode;
    private final String activeProfile;

    public WechatLoginServiceImpl(final WechatCode2SessionClient code2SessionClient,
            final BaseMapper<WechatIdentity> identityMapper, final AccountService accountService,
            final AuthService authService,
            final String appId, final String appSecret, final String portalCode, final String activeProfile) {
        this.code2SessionClient = code2SessionClient;
        this.identityMapper = identityMapper;
        this.accountService = accountService;
        this.authService = authService;
        this.appId = appId;
        this.appSecret = appSecret;
        this.portalCode = portalCode;
        this.activeProfile = activeProfile;
    }

    @Autowired
    public WechatLoginServiceImpl(final WechatCode2SessionClient code2SessionClient,
            final BaseMapper<WechatIdentity> identityMapper, final AccountService accountService,
            final AuthService authService,
            final WechatLoginConfig.Properties properties,
            final org.springframework.core.env.Environment environment) {
        this(code2SessionClient, identityMapper, accountService, authService,
                properties.getAppId(), properties.getAppSecret(), properties.getPortalCode(),
                String.join(",", environment.getActiveProfiles()));
    }

    @Override
    public LoginDTO login(final WechatLoginVO request) {
        if (request == null || !StringUtils.hasText(request.getCode())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "微信登录code不能为空");
        }
        if (!StringUtils.hasText(activeProfile) || !java.util.Arrays.asList(activeProfile.split(",")).contains("prod")) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信小程序登录仅允许在生产环境启用");
        }
        if (!StringUtils.hasText(appId) || !StringUtils.hasText(appSecret)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信小程序登录渠道未配置");
        }
        if (StringUtils.hasText(request.getAppId()) && !appId.equals(request.getAppId())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "微信小程序AppID不匹配");
        }

        final WechatCode2SessionResult result = code2SessionClient.exchange(appId, appSecret, request.getCode());
        final WechatIdentity identity = findOrBind(result);
        final SysAccount account = accountService.findEnabledAccountForSubject(USER_SUBJECT_TYPE,
                identity.getUserId(), portalCode);
        return authService.loginAccount(account, portalCode);
    }

    private WechatIdentity findOrBind(final WechatCode2SessionResult result) {
        if (result == null || !StringUtils.hasText(result.openId())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信登录凭证校验失败");
        }
        final LambdaQueryWrapper<WechatIdentity> identityQuery = new LambdaQueryWrapper<WechatIdentity>()
                .eq(WechatIdentity::getAppId, appId).eq(WechatIdentity::getOpenId, result.openId());
        final WechatIdentity existing = identityMapper.selectOne(identityQuery);
        final LocalDateTime now = LocalDateTime.now();
        if (existing != null) {
            if (result.unionId() != null) {
                existing.setUnionId(result.unionId());
            }
            existing.setLastLoginTime(now);
            identityMapper.updateById(existing);
            return existing;
        }
        throw new BusinessException(CommonErrorCode.NOT_FOUND, "微信用户未绑定商城主体");
    }
}
