package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class InternalRelayConfigurationContractTest {

    private static final List<String> CALLER_CONFIGS = List.of(
            "mall-user/src/main/resources/application.yml",
            "mall-trade/src/main/resources/application.yml",
            "mall-payment/src/main/resources/application.yml",
            "mall-aftersale/src/main/resources/application.yml",
            "mall-finance/src/main/resources/application.yml",
            "mall-job/src/main/resources/application.yml",
            "mall-gateway/src/main/resources/application.yml");
    private static final String MAPPING =
            "internal-relay-secret: ${MALL_INTERNAL_RELAY_SECRET:}";

    @Test
    void everyRelayCallerAndProductionConfigMapsComposeSecret() throws Exception {
        final Path root = findProjectRoot();
        for (String config : CALLER_CONFIGS) {
            assertTrue(Files.readString(root.resolve(config)).contains(MAPPING), config);
        }
        assertTrue(Files.readString(root.resolve("deploy/docker-compose.yml"))
                .contains("MALL_INTERNAL_RELAY_SECRET:"));
        final String nacosPublisher = Files.readString(root.resolve("deploy/scripts/publish-nacos-configs.sh"));
        assertTrue(nacosPublisher.contains("RELAY_SECRET="), "Nacos 发布脚本读取 Relay 密钥");
        assertTrue(nacosPublisher.contains("internal-relay-secret: ${RELAY_SECRET}"),
                "Nacos 公共配置发布 Relay 密钥");
    }

    private static Path findProjectRoot() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.exists(path.resolve("deploy/docker-compose.yml"))) {
            path = path.getParent();
        }
        if (path == null) {
            throw new IllegalStateException("项目根目录不存在");
        }
        return path;
    }
}
