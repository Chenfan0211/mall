package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mall.common.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class CurrentUserTest {

    @Test
    void publicResolverMustNotAcceptClientFallbackIdentity() {
        assertFalse(java.util.Arrays.stream(CurrentUser.class.getDeclaredMethods())
                .anyMatch(method -> method.getParameterCount() == 1
                        && method.getParameterTypes()[0] == Long.class));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void requireId_withoutGatewayPrincipal_throwsUnauthorized() {
        assertThrows(BusinessException.class, CurrentUser::requireId);
    }

    @Test
    void requireId_usesGatewayPrincipalId() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new MallLoginUser(740001L, "user"), null, java.util.List.of()));

        assertEquals(740001L, CurrentUser.requireId());
    }

    @Test
    void idOrNull_returnsAuthenticatedSubject() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new MallLoginUser(111L, "user", "user-h5", 1L, 990001L), null, java.util.List.of()));

        assertEquals(990001L, CurrentUser.idOrNull());
    }

    @Test
    void idOrNull_returnsNullForAnonymousRequest() {
        final var anonymous = new org.springframework.security.authentication.AnonymousAuthenticationToken(
                "anon", "anonymous",
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ANONYMOUS")));
        SecurityContextHolder.getContext().setAuthentication(anonymous);

        assertEquals(null, CurrentUser.idOrNull());
    }

    @Test
    void requireSubjectType_usesGatewayPrincipalSubjectType() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new MallLoginUser(111L, "user", "user-h5", 6L, 990001L),
                        null, java.util.List.of()));

        assertEquals(6L, CurrentUser.requireSubjectType());
    }

    @Test
    void requireSubjectType_withoutSubjectType_throwsUnauthorized() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new MallLoginUser(111L, "user"),
                        null, java.util.List.of()));

        assertThrows(BusinessException.class, CurrentUser::requireSubjectType);
    }
}
