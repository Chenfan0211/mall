package com.mall.auth.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.auth.service.AuthService;
import com.mall.auth.service.WechatLoginService;
import com.mall.common.security.InMemoryRevocationStore;
import com.mall.common.security.LoginTokenCodec;
import com.mall.common.security.LoginTokenDTO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class AuthControllerLogoutTest {

    @Test
    void logoutRevokesAccessTokenAndRefreshSession() {
        final InMemoryRevocationStore store = new InMemoryRevocationStore();
        final LoginTokenCodec codec = new LoginTokenCodec(new ObjectMapper(),
                "access-secret-32-characters-value", "refresh-secret-32-characters-value", store);
        final LoginTokenDTO access = new LoginTokenDTO();
        access.setAccountId(740010L);
        access.setSessionId("sandbox:session-1");
        final String encoded = codec.encode(access, "access", 300L);
        codec.registerSession("sandbox:session-1", "refresh-jti", 300L);
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + encoded);
        final AuthController controller = new AuthController(
                org.mockito.Mockito.mock(AuthService.class), codec, org.mockito.Mockito.mock(WechatLoginService.class));

        controller.logout(request);

        assertFalse(codec.isSessionActive("sandbox:session-1", "refresh-jti"));
        org.junit.jupiter.api.Assertions.assertNull(codec.decode(encoded, "access"));
    }
}
