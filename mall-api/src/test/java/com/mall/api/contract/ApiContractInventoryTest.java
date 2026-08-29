package com.mall.api.contract;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ApiContractInventoryTest {

    private static final Pattern CLASS_MAPPING = Pattern.compile("@RequestMapping\\(\\\"([^\\\"]*)\\\"\\)");
    private static final Pattern WRITE_MAPPING = Pattern.compile("@(Post|Put|Patch|Delete)Mapping(?:\\(\\\"([^\\\"]*)\\\"\\))?");
    private static final Pattern INVENTORY_ROW = Pattern.compile("\\|\\s*(POST|PUT|PATCH|DELETE)\\s*\\|\\s*`?([^|`]+)`?\\s*\\|\\s*([^|]+)\\|\\s*([^|]+)\\|\\s*([^|]+)\\|\\s*([^|]+)\\|");

    @Test
    void everyControllerWriteRouteHasAnInventoryContract() throws IOException {
        Path repository = repositoryRoot();
        Path inventory = repository.resolve("docs/上线阻断项-写入口清单.md");
        assertTrue(Files.exists(inventory), "写入口清单不存在: " + inventory);

        Set<String> inventoryRoutes = new HashSet<>();
        List<String> duplicateRoutes = new ArrayList<>();
        List<String> malformedRows = new ArrayList<>();
        try (Stream<String> lines = Files.lines(inventory, StandardCharsets.UTF_8)) {
            lines.filter(line -> line.trim().startsWith("|"))
                    .forEach(line -> {
                        Matcher row = INVENTORY_ROW.matcher(line);
                        if (row.matches()) {
                            String method = row.group(1);
                            String url = row.group(2).trim();
                            String permission = row.group(3).trim();
                            String owner = row.group(4).trim();
                            String transition = row.group(5).trim();
                            String idempotency = row.group(6).trim();
                            if (!inventoryRoutes.add(method + " " + url)) {
                                duplicateRoutes.add(method + " " + url);
                            }
                            if (permission.isBlank() || owner.isBlank() || transition.isBlank()
                                    || idempotency.isBlank() || "-".equals(idempotency)) {
                                malformedRows.add(method + " " + url);
                            }
                        }
                    });
        }
        assertFalse(inventoryRoutes.isEmpty(), "写入口清单没有可解析的契约行");
        assertTrue(duplicateRoutes.isEmpty(), "写入口必须唯一，发现重复: " + duplicateRoutes);
        assertTrue(malformedRows.isEmpty(), "写入口缺少权限/归属/状态/幂等说明: " + malformedRows);

        List<String> missingRoutes = new ArrayList<>();
        try (Stream<Path> files = Files.walk(repository)) {
            files.filter(path -> path.toString().replace('\\', '/').matches(".*/mall-[^/]+/src/main/java/.*/controller/.*Controller\\.java"))
                    .forEach(path -> collectMissingRoutes(path, inventoryRoutes, missingRoutes));
        }
        assertTrue(missingRoutes.isEmpty(), "Controller 写路由未建立唯一契约: " + missingRoutes);
    }

    private static void collectMissingRoutes(Path controller, Set<String> inventoryRoutes,
            List<String> missingRoutes) {
        try {
            String source = Files.readString(controller, StandardCharsets.UTF_8);
            Matcher classMatcher = CLASS_MAPPING.matcher(source);
            if (!classMatcher.find()) {
                return;
            }
            String classPath = normalize(classMatcher.group(1));
            Matcher writeMatcher = WRITE_MAPPING.matcher(source);
            while (writeMatcher.find()) {
                String method = writeMatcher.group(1).toUpperCase();
                String methodPath = writeMatcher.group(2) == null ? "" : writeMatcher.group(2);
                String route = classPath + normalize(methodPath);
                if (!inventoryRoutes.contains(method + " " + route)) {
                    missingRoutes.add(method + " " + route + " (" + controller + ")");
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("无法读取 Controller: " + controller, e);
        }
    }

    private static String normalize(String path) {
        if (path == null || path.isBlank()) {
            return "";
        }
        return path.startsWith("/") ? path : "/" + path;
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath().normalize();
        if (current.getFileName().toString().equals("mall-api")) {
            return current.getParent();
        }
        return current;
    }
}
