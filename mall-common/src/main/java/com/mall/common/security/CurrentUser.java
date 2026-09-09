package com.mall.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;

/** Resolves the authenticated subject propagated by the gateway. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long idOrNull() {
        final Authentication authentication = resolveAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        if (authentication.getPrincipal() instanceof MallLoginUser loginUser
                && (loginUser.getSubjectId() != null || loginUser.getAccountId() != null)) {
            return loginUser.getSubjectId() != null ? loginUser.getSubjectId() : loginUser.getAccountId();
        }
        // 只信任网关构造的商城登录主体，不接受请求参数或测试运行时回退。
        return null;
    }

    private static Authentication resolveAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            final var attributes = RequestContextHolder.getRequestAttributes();
            if (attributes instanceof ServletRequestAttributes servletAttributes) {
                final HttpServletRequest request = servletAttributes.getRequest();
                if (request.getUserPrincipal() instanceof Authentication requestAuthentication) {
                    authentication = requestAuthentication;
                }
                if (authentication == null && request.getSession(false) != null) {
                    final Object context = request.getSession(false).getAttribute("SPRING_SECURITY_CONTEXT");
                    if (context instanceof org.springframework.security.core.context.SecurityContext securityContext) {
                        authentication = securityContext.getAuthentication();
                    }
                }
            }
        }
        return authentication;
    }

    public static Long requireId() {
        final Long id = idOrNull();
        if (id == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未登录或登录已失效");
        }
        return id;
    }

    public static Long requireAccountId() {
        final Authentication authentication = resolveAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getPrincipal() instanceof MallLoginUser loginUser
                && loginUser.getAccountId() != null) {
            return loginUser.getAccountId();
        }
        throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未登录或登录已失效");
    }

    public static Long requireSubjectType() {
        final Authentication authentication = resolveAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getPrincipal() instanceof MallLoginUser loginUser
                && loginUser.getSubjectType() != null) {
            return loginUser.getSubjectType();
        }
        throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "认证主体类型缺失或登录已失效");
    }

}
