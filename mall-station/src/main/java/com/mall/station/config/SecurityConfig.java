package com.mall.station.config;

import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.PortalAuthorization;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.station.service.StationFailureAuditService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PortalAuthorization portalAuthorization() {
        return new PortalAuthorization();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http,
            final org.springframework.core.env.Environment environment,
            final StationFailureAuditService failureAuditService,
            final ObjectMapper objectMapper) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new GatewayAuthenticationFilter(environment), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new StationCommandFailureAuditFilter(failureAuditService, objectMapper),
                        AnonymousAuthenticationFilter.class)
                .addFilterAfter(new StationWriteCapabilityFilter(environment),
                        StationCommandFailureAuditFilter.class)
                .authorizeHttpRequests(registry -> registry.anyRequest().authenticated());
        return http.build();
    }
}
