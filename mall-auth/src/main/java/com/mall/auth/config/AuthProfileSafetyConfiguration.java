package com.mall.auth.config;

import com.mall.common.security.RuntimeProfileSafety;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

@Configuration
public class AuthProfileSafetyConfiguration {

    @Bean
    public AuthProfileSafetyGuard authProfileSafetyGuard(final Environment environment) {
        RuntimeProfileSafety.requireSingleRuntimeProfile(environment);
        return new AuthProfileSafetyGuard();
    }

    public static final class AuthProfileSafetyGuard {
        private AuthProfileSafetyGuard() {
        }
    }
}
