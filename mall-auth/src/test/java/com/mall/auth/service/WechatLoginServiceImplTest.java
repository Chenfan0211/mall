package com.mall.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.WechatLoginVO;
import com.mall.auth.entity.WechatIdentity;
import com.mall.auth.integration.WechatCode2SessionClient;
import com.mall.auth.integration.WechatCode2SessionResult;
import com.mall.auth.service.impl.WechatLoginServiceImpl;
import com.mall.common.exception.BusinessException;
import com.mall.system.entity.SysAccount;
import com.mall.system.service.AccountService;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WechatLoginServiceImplTest {

    @Mock private WechatCode2SessionClient code2SessionClient;
    @Mock private BaseMapper<WechatIdentity> identityMapper;
    @Mock private AccountService accountService;
    @Mock private AuthService authService;

    @Test
    void nonProdRejectsBeforeCallingWechat() {
        final WechatLoginServiceImpl service = service("dev", "wx-app", "wx-secret");
        final WechatLoginVO request = request("code", "wx-app");

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.login(request));

        assertEquals("微信小程序登录仅允许在生产环境启用", exception.getMessage());
        verify(code2SessionClient, never()).exchange(any(), any(), any());
    }

    @Test
    void productionWithoutCredentialsRejectsBeforeCallingWechat() {
        final WechatLoginServiceImpl service = service("prod", "", "");

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.login(request("code", "")));

        assertEquals("微信小程序登录渠道未配置", exception.getMessage());
        verify(code2SessionClient, never()).exchange(any(), any(), any());
    }

    @Test
    void unboundIdentityRejectsWithoutLookingUpLegacyOpenIdOrCreatingBinding() {
        final WechatLoginServiceImpl service = service("prod", "wx-app", "wx-secret");
        final WechatLoginVO request = request("code", "wx-app");
        final WechatCode2SessionResult session = new WechatCode2SessionResult("openid", "session-key", "unionid");

        when(code2SessionClient.exchange("wx-app", "wx-secret", "code")).thenReturn(session);
        when(identityMapper.selectOne(any())).thenReturn(null);

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.login(request));

        assertEquals("微信用户未绑定商城主体", exception.getMessage());
        verify(identityMapper, never()).insert(any(WechatIdentity.class));
        verifyNoInteractions(accountService, authService);
    }

    @Test
    void sameOpenIdInDifferentAppIdsUsesEachAppIdentitySubject() {
        final WechatLoginServiceImpl firstApp = service("prod", "wx-app-a", "wx-secret");
        final WechatLoginServiceImpl secondApp = service("prod", "wx-app-b", "wx-secret");
        final WechatIdentity firstIdentity = identity(900001L, 740001L, "wx-app-a", "shared-openid");
        final WechatIdentity secondIdentity = identity(900002L, 740002L, "wx-app-b", "shared-openid");
        final SysAccount firstAccount = account(740010L, 740001L);
        final SysAccount secondAccount = account(740020L, 740002L);
        final LoginDTO firstToken = new LoginDTO();
        final LoginDTO secondToken = new LoginDTO();

        when(code2SessionClient.exchange("wx-app-a", "wx-secret", "code-a"))
                .thenReturn(new WechatCode2SessionResult("shared-openid", "session-key-a", null));
        when(code2SessionClient.exchange("wx-app-b", "wx-secret", "code-b"))
                .thenReturn(new WechatCode2SessionResult("shared-openid", "session-key-b", null));
        when(identityMapper.selectOne(any())).thenReturn(firstIdentity, secondIdentity);
        when(accountService.findEnabledAccountForSubject(6L, 740001L, "user-h5")).thenReturn(firstAccount);
        when(accountService.findEnabledAccountForSubject(6L, 740002L, "user-h5")).thenReturn(secondAccount);
        when(authService.loginAccount(firstAccount, "user-h5")).thenReturn(firstToken);
        when(authService.loginAccount(secondAccount, "user-h5")).thenReturn(secondToken);

        assertEquals(firstToken, firstApp.login(request("code-a", "wx-app-a")));
        assertEquals(secondToken, secondApp.login(request("code-b", "wx-app-b")));

        verify(accountService).findEnabledAccountForSubject(6L, 740001L, "user-h5");
        verify(accountService).findEnabledAccountForSubject(6L, 740002L, "user-h5");
    }

    @Test
    void repeatedIdentityUpdatesBindingInsteadOfInsertingAnotherRow() {
        final WechatLoginServiceImpl service = service("prod", "wx-app", "wx-secret");
        final WechatIdentity identity = identity(900001L, 740001L, "wx-app", "openid");
        final SysAccount account = account(740010L, 740001L);
        final LoginDTO expected = new LoginDTO();
        when(code2SessionClient.exchange("wx-app", "wx-secret", "code"))
                .thenReturn(new WechatCode2SessionResult("openid", "session-key", null));
        when(identityMapper.selectOne(any())).thenReturn(identity);
        when(accountService.findEnabledAccountForSubject(6L, 740001L, "user-h5")).thenReturn(account);
        when(authService.loginAccount(account, "user-h5")).thenReturn(expected);

        assertEquals(expected, service.login(request("code", "wx-app")));
        verify(identityMapper).updateById(identity);
        verify(identityMapper, never()).insert((WechatIdentity) any());
        assertNotNull(identity.getLastLoginTime());
    }

    private WechatLoginServiceImpl service(final String profile, final String appId, final String secret) {
        return new WechatLoginServiceImpl(code2SessionClient, identityMapper, accountService,
                authService, appId, secret, "user-h5", profile);
    }

    private WechatLoginVO request(final String code, final String appId) {
        final WechatLoginVO request = new WechatLoginVO();
        request.setCode(code);
        request.setAppId(appId);
        request.setDeviceIdempotentKey("device-key");
        return request;
    }

    private WechatIdentity identity(final long id, final long userId, final String appId, final String openId) {
        final WechatIdentity identity = new WechatIdentity();
        identity.setId(id);
        identity.setUserId(userId);
        identity.setAppId(appId);
        identity.setOpenId(openId);
        return identity;
    }

    private SysAccount account(final long id, final long subjectId) {
        final SysAccount account = new SysAccount();
        account.setId(id);
        account.setSubjectType(6L);
        account.setSubjectId(subjectId);
        account.setUsername("test_user_" + subjectId);
        account.setLoginPortalCode("user-h5");
        return account;
    }
}
