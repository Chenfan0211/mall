package com.mall.common.security;

import java.util.Set;

public final class InternalDataPermissionContext {

    private static final ThreadLocal<Set<String>> ALLOWED_STATEMENTS = new ThreadLocal<>();

    private InternalDataPermissionContext() {
    }

    public static void allow(final String mappedStatementId) {
        ALLOWED_STATEMENTS.set(Set.of(mappedStatementId));
    }

    public static boolean isAllowed(final String mappedStatementId) {
        final Set<String> statements = ALLOWED_STATEMENTS.get();
        return statements != null && statements.contains(mappedStatementId);
    }

    public static void clear() {
        ALLOWED_STATEMENTS.remove();
    }
}
