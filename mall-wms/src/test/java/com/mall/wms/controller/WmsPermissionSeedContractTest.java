package com.mall.wms.controller;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class WmsPermissionSeedContractTest {

    @Test
    void warehouseRoles_haveLeastPrivilegeWriteAuthorities() throws IOException {
        final String sql = Files.readString(repositoryRoot().resolve("Sql/mall.sql"), StandardCharsets.UTF_8);

        assertSeeded(sql, 21003L, "wms:receive", "confirm");
        assertSeeded(sql, 21004L, "wms:pick", "complete");
        assertSeeded(sql, 21005L, "wms:recheck", "view");
        assertSeeded(sql, 21005L, "wms:recheck", "complete");
        assertSeeded(sql, 21005L, "wms:loading", "complete");
        assertSeeded(sql, 21005L, "wms:outbound", "confirm");
        assertSeeded(sql, 21006L, "wms:delivery", "start");
        assertSeeded(sql, 21006L, "wms:delivery-station", "arrive");

        for (List<String> permission : List.of(
                List.of("wms:receive", "confirm"),
                List.of("wms:putaway", "confirm"),
                List.of("wms:pick", "complete"),
                List.of("wms:recheck", "view"),
                List.of("wms:recheck", "complete"),
                List.of("wms:loading", "complete"),
                List.of("wms:outbound", "confirm"),
                List.of("wms:delivery", "start"),
                List.of("wms:delivery-station", "arrive"),
                List.of("wms:return", "handover"))) {
            assertSeeded(sql, 21001L, permission.get(0), permission.get(1));
        }
    }

    @Test
    void warehouseAuthorities_arePartOfVersionedUpgradeMigration() throws IOException {
        final Path root = repositoryRoot();
        final String sql = Files.readString(root.resolve("Sql/mall.sql"), StandardCharsets.UTF_8);
        final String manifest = Files.readString(root.resolve("Sql/migration-manifest.tsv"), StandardCharsets.UTF_8);
        final String version = "2026-09-07-wms-write-authorities-v1";

        final int migrationBegin = sql.indexOf("-- MALL-MIGRATION-BEGIN: " + version);
        final int seedBegin = sql.indexOf("-- MALL-PRODUCTION-SEED-BEGIN: wms-write-authorities-v1");
        final int seedEnd = sql.indexOf("-- MALL-PRODUCTION-SEED-END: wms-write-authorities-v1");
        final int migrationEnd = sql.indexOf("-- MALL-MIGRATION-END: " + version);

        assertTrue(migrationBegin >= 0 && migrationBegin < seedBegin
                        && seedBegin < seedEnd && seedEnd < migrationEnd,
                "WMS 权限种子必须同时进入版本化升级段，确保已有数据库可获得权限");
        assertTrue(manifest.contains(version + "\t"), "迁移清单缺少 WMS 权限升级版本");
    }

    private void assertSeeded(final String sql, final long roleId, final String module, final String button) {
        final String marker = roleId + ", '" + expectedPortal(roleId) + "', '" + module + "', '" + button + "'";
        assertTrue(sql.contains(marker), "缺少 WMS 精确权限种子: " + marker);
    }

    private String expectedPortal(final long roleId) {
        return roleId == 21001L ? "wms-admin" : "warehouse-h5";
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null && !Files.isDirectory(current.resolve("Sql"))) {
            current = current.getParent();
        }
        if (current == null) {
            throw new IllegalStateException("找不到项目 Sql 目录");
        }
        return current;
    }
}
