package com.mall.common.security;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.env.Environment;

/** Runtime modes carry different trust boundaries and must never be combined. */
public final class RuntimeProfileSafety {
    private static final Set<String> EXCLUSIVE_PROFILES = Set.of("test", "sandbox", "prod");

    private RuntimeProfileSafety() {
    }

    public static void requireSingleRuntimeProfile(final Environment environment) {
        requireSingleRuntimeProfile(environment == null ? new String[0] : environment.getActiveProfiles());
    }

    public static void requireSingleRuntimeProfile(final String activeProfiles) {
        requireSingleRuntimeProfile((activeProfiles == null ? "" : activeProfiles).split(","));
    }

    public static void requireSingleRuntimeProfile(final String... activeProfiles) {
        final Set<String> enabled = Arrays.stream(activeProfiles == null ? new String[0] : activeProfiles)
                .map(value -> value == null ? "" : value.trim())
                .filter(EXCLUSIVE_PROFILES::contains)
                .collect(Collectors.toSet());
        if (enabled.size() > 1) {
            throw new IllegalStateException("test、sandbox 与 prod Profile 不允许同时启用");
        }
    }
}
