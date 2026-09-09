package com.mall.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.api.auth.dto.LoginDTO;
import com.mall.api.auth.vo.WechatLoginVO;
import com.mall.auth.entity.WechatIdentity;
import com.mall.auth.service.impl.SandboxWechatLoginService;
import com.mall.common.exception.BusinessException;
import com.mall.system.entity.SysAccount;
import com.mall.system.service.AccountService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SandboxWechatLoginServiceTest {

    @Mock private BaseMapper<WechatIdentity> identityMapper;
    @Mock private AccountService accountService;
    @Mock private AuthService authService;

    @Test
    void configuredAliasLogsInOnlyItsBoundConsumerUser() {
        final SandboxWechatLoginService service = service(Map.of("buyer-a", "ACC_TEST_USER_H5"));
        final WechatIdentity identity = new WechatIdentity();
        identity.setUserId(740001L);
        final SysAccount account = consumerAccount(740010L, 740001L);
        final LoginDTO expected = new LoginDTO();
        when(identityMapper.selectOne(any())).thenReturn(identity);
        when(accountService.findEnabledAccountForSubject(6L, 740001L, "user-h5")).thenReturn(account);
        when(authService.loginAccount(account, "user-h5")).thenReturn(expected);

        assertEquals(expected, service.login(request("buyer-a")));
        assertEquals("SANDBOX", expected.getEnvironmentMode());

        verify(accountService).findEnabledAccountForSubject(6L, 740001L, "user-h5");
        verify(authService).loginAccount(account, "user-h5");
    }

    @Test
    void unknownAliasIsRejectedBeforeAnyIdentityOrAccountLookup() {
        final SandboxWechatLoginService service = service(Map.of("buyer-a", "ACC_TEST_USER_H5"));

        assertThrows(BusinessException.class, () -> service.login(request("740001")));

        verifyNoInteractions(identityMapper, accountService, authService);
    }

    @Test
    void nonConsumerAccountIsRejectedEvenWhenAliasHasAnIdentityBinding() {
        final SandboxWechatLoginService service = service(Map.of("buyer-a", "ACC_TEST_USER_H5"));
        final WechatIdentity identity = new WechatIdentity();
        identity.setUserId(50001L);
        final SysAccount warehouseAccount = new SysAccount();
        warehouseAccount.setId(807000L);
        warehouseAccount.setSubjectType(3L);
        warehouseAccount.setSubjectId(50001L);
        warehouseAccount.setLoginPortalCode("warehouse-h5");
        when(identityMapper.selectOne(any())).thenReturn(identity);
        when(accountService.findEnabledAccountForSubject(6L, 50001L, "user-h5")).thenReturn(warehouseAccount);

        assertThrows(BusinessException.class, () -> service.login(request("buyer-a")));

        verify(authService, never()).loginAccount(any(), any());
    }

    @Test
    void identityMustResolveToTheAliasMappedConsumerAccountNumber() {
        final SandboxWechatLoginService service = service(Map.of("buyer-a", "ACC_TEST_USER_H5"));
        final WechatIdentity identity = new WechatIdentity();
        identity.setUserId(740001L);
        final SysAccount anotherConsumer = consumerAccount(740010L, 740001L);
        anotherConsumer.setAccountNo("ACC_ANOTHER_USER_H5");
        when(identityMapper.selectOne(any())).thenReturn(identity);
        when(accountService.findEnabledAccountForSubject(6L, 740001L, "user-h5")).thenReturn(anotherConsumer);

        assertThrows(BusinessException.class, () -> service.login(request("buyer-a")));

        verify(authService, never()).loginAccount(any(), any());
    }

    private SandboxWechatLoginService service(final Map<String, String> aliases) {
        return new SandboxWechatLoginService(identityMapper, accountService, authService, aliases);
    }

    private WechatLoginVO request(final String code) {
        final WechatLoginVO request = new WechatLoginVO();
        request.setCode(code);
        request.setDeviceIdempotentKey("sandbox-device-key");
        return request;
    }

    private SysAccount consumerAccount(final long id, final long userId) {
        final SysAccount account = new SysAccount();
        account.setId(id);
        account.setAccountNo("ACC_TEST_USER_H5");
        account.setSubjectType(6L);
        account.setSubjectId(userId);
        account.setLoginPortalCode("user-h5");
        return account;
    }
}
