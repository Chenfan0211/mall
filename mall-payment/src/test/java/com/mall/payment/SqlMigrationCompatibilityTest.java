package com.mall.payment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SqlMigrationCompatibilityTest {

    @Test
    void refundAndCommissionUniqueIndexesUseMysql84CompatibleConditionalDdl() throws IOException {
        final String sql = Files.readString(Path.of("..", "Sql", "mall.sql"), StandardCharsets.UTF_8);

        assertFalse(sql.contains("ADD UNIQUE INDEX IF NOT EXISTS"));
        assertTrue(sql.contains("information_schema.statistics"));
        assertTrue(sql.contains("PREPARE"));
        assertTrue(sql.contains("EXECUTE"));
        assertFalse(sql.contains("SELECT biz_no, COUNT(*) AS duplicate_count"));
        assertFalse(sql.contains("SELECT biz_no, flow_type, COUNT(*) AS duplicate_count"));
        assertTrue(sql.contains("SET @fin_account_flow_duplicate_count = ("));
        assertTrue(sql.contains("SET @pay_fund_flow_duplicate_count = ("));
        assertTrue(sql.contains("SIGNAL SQLSTATE '45000'"));

        final int finDuplicateCount = sql.indexOf("SET @fin_account_flow_duplicate_count = (");
        final int payDuplicateCount = sql.indexOf("SET @pay_fund_flow_duplicate_count = (");
        final int duplicatePreflightEnd = sql.indexOf("DROP PROCEDURE IF EXISTS mall_verify_refund_flow_unique_indexes;");
        final int duplicateSignal = sql.indexOf("SIGNAL SQLSTATE '45000'");
        final int finIndexDdl = sql.indexOf("ALTER TABLE fin_account_flow ADD UNIQUE INDEX uk_fin_account_flow_biz_no");
        final int payIndexDdl = sql.indexOf("ALTER TABLE pay_fund_flow ADD UNIQUE INDEX uk_pay_fund_flow_biz_type");

        final String finDuplicatePreflight = sql.substring(finDuplicateCount, payDuplicateCount);
        final String payDuplicatePreflight = sql.substring(payDuplicateCount, duplicatePreflightEnd);

        assertTrue(finDuplicateCount < duplicateSignal);
        assertTrue(payDuplicateCount < duplicateSignal);
        assertTrue(duplicateSignal < finIndexDdl);
        assertTrue(duplicateSignal < payIndexDdl);
        assertFalse(finDuplicatePreflight.contains("WHERE is_deleted = 0"));
        assertFalse(payDuplicatePreflight.contains("WHERE is_deleted = 0"));
    }

    @Test
    void afterSaleRefundMigrationHardBlocksEveryUnmappableRowBeforeExactUniqueIndex() throws IOException {
        final String sql = Files.readString(Path.of("..", "Sql", "mall.sql"), StandardCharsets.UTF_8);
        final int round4 = sql.indexOf("Task 5 fix round 4");
        assertTrue(round4 >= 0);
        final String migration = sql.substring(round4);
        assertTrue(migration.contains("current_refund_no"));
        assertTrue(migration.contains("after_sale.status = 35"));
        assertTrue(migration.contains("refund_trade.refund_status IN (10, 20)"));
        assertTrue(migration.contains("SIGNAL SQLSTATE '45000'"));
        assertTrue(migration.contains("after_sale_id IS NULL"));
        assertTrue(migration.contains("order_item_id IS NULL"));
        assertTrue(migration.contains("SET @pay_refund_business_index_column_count = ("));
        assertTrue(migration.contains("@pay_refund_business_index_column_count <> 2"));
        final String duplicatePreflight = migration.substring(
                migration.indexOf("SET @pay_refund_business_duplicate_count"),
                migration.indexOf("SET @after_sale_processing_refund_anomaly_count"));
        assertFalse(duplicatePreflight.contains("is_deleted"));
        assertTrue(migration.indexOf("SIGNAL SQLSTATE '45000'")
                < migration.indexOf("ALTER TABLE pay_refund_trade ADD UNIQUE INDEX uk_pay_refund_after_sale_item"));
    }

    @Test
    void splitRecoveryColumnsExistInBaseSchemaAndMigrateIndependently() throws IOException {
        final String sql = Files.readString(Path.of("..", "Sql", "mall.sql"), StandardCharsets.UTF_8);
        final int tableStart = sql.indexOf("CREATE TABLE IF NOT EXISTS fin_split_flow (");
        final int tableEnd = sql.indexOf(") ENGINE=InnoDB", tableStart);
        assertTrue(tableStart >= 0);
        assertTrue(tableEnd > tableStart);

        final String baseSchema = sql.substring(tableStart, tableEnd);
        assertTrue(baseSchema.contains("retry_count INT NOT NULL DEFAULT 0"));
        assertTrue(baseSchema.contains("last_retry_key VARCHAR(128) NULL"));

        final int migrationStart = sql.indexOf("-- 2026-09-02 Finance 分账失败恢复字段向前兼容迁移。");
        assertTrue(migrationStart >= 0);
        final String migration = sql.substring(migrationStart);
        assertCompleteColumnMigration(migration, "retry_count",
                "ALTER TABLE fin_split_flow ADD COLUMN retry_count INT NOT NULL DEFAULT 0");
        assertCompleteColumnMigration(migration, "last_retry_key",
                "ALTER TABLE fin_split_flow ADD COLUMN last_retry_key VARCHAR(128) NULL");
    }

    private static void assertCompleteColumnMigration(final String migration, final String columnName,
            final String alterSql) {
        final String columnCheck = "AND column_name='" + columnName + "'";
        final int columnCheckIndex = migration.indexOf(columnCheck);
        assertTrue(columnCheckIndex >= 0, "缺少字段信息架构检查: " + columnName);

        final int segmentStart = migration.lastIndexOf("SET @sql = IF(", columnCheckIndex);
        final int nextSegmentStart = migration.indexOf("SET @sql = IF(", columnCheckIndex + columnCheck.length());
        final int segmentEnd = nextSegmentStart < 0 ? migration.length() : nextSegmentStart;
        assertTrue(segmentStart >= 0 && segmentStart < columnCheckIndex,
                "无法定位字段迁移片段起点: " + columnName);
        final String segment = migration.substring(segmentStart, segmentEnd);

        final int selectIndex = segment.indexOf("SELECT COUNT(*) FROM information_schema.columns");
        final int localColumnCheckIndex = segment.indexOf(columnCheck);
        final int alterIndex = segment.indexOf(alterSql);
        final int prepareIndex = segment.indexOf("PREPARE stmt FROM @sql;");
        final int executeIndex = segment.indexOf("EXECUTE stmt;");
        final int deallocateIndex = segment.indexOf("DEALLOCATE PREPARE stmt;");
        assertTrue(selectIndex >= 0
                        && selectIndex < localColumnCheckIndex
                        && localColumnCheckIndex < alterIndex
                        && alterIndex < prepareIndex
                        && prepareIndex < executeIndex
                        && executeIndex < deallocateIndex,
                "字段迁移必须按 SELECT/column_name/ALTER/PREPARE/EXECUTE/DEALLOCATE 完整执行: " + columnName);
    }
}
