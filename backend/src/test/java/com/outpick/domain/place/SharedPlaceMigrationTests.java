package com.outpick.domain.place;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class SharedPlaceMigrationTests {
    @Container static MySQLContainer mysql = new MySQLContainer("mysql:8.4.13");

    @Test
    @DisplayName("팀원 V41·V42 이후 추가 스키마와 공통 데이터를 신규 DB에 순서대로 적용하고 재실행해도 중복되지 않는다")
    void allMigrationsApplyOnce() throws Exception {
        var flyway=Flyway.configure().dataSource(mysql.getJdbcUrl(),mysql.getUsername(),mysql.getPassword())
                .locations("classpath:db/migration").load();
        flyway.migrate();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("46");
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        try(var connection=java.sql.DriverManager.getConnection(mysql.getJdbcUrl(),mysql.getUsername(),mysql.getPassword());
            var statement=connection.createStatement()) {
            try(var rows=statement.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name IN ('member_interest','correction_request','refresh_token')")) {
                rows.next();assertThat(rows.getInt(1)).isEqualTo(3);
            }
            try(var rows=statement.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='place_error_report'")) {
                rows.next();assertThat(rows.getInt(1)).isZero();
            }
            try(var rows=statement.executeQuery("SELECT COUNT(*) FROM place_detail_fact WHERE evidence_key IS NOT NULL")) {
                rows.next();assertThat(rows.getLong(1)).isPositive();
            }
        }
    }
}
