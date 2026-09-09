package com.mall.auth.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mall.wechat.sandbox")
public class SandboxWechatLoginProperties {

    private Map<String, String> aliases = new LinkedHashMap<>();

    public Map<String, String> getAliases() {
        return aliases;
    }

    public void setAliases(final Map<String, String> aliases) {
        this.aliases = aliases == null ? new LinkedHashMap<>() : new LinkedHashMap<>(aliases);
    }
}
