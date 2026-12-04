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
                .locations("classpath:db/migration","classpath:db/shared-data").load();
        flyway.migrate();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("64");
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        try(var connection=java.sql.DriverManager.getConnection(mysql.getJdbcUrl(),mysql.getUsername(),mysql.getPassword());
            var statement=connection.createStatement()) {
            try (var rows = statement.executeQuery("""
                    SELECT index_name, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS cols
                    FROM information_schema.statistics
                    WHERE table_schema=DATABASE() AND table_name='place'
                      AND index_name IN ('ix_place_public_name','ix_place_public_coordinates')
                    GROUP BY index_name ORDER BY index_name
                    """)) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString("cols")).isEqualTo("publish_status,latitude,longitude");
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString("cols")).isEqualTo("publish_status,name,place_id");
            }
            try(var rows=statement.executeQuery("""
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = DATABASE()
                      AND table_name IN ('member_interest', 'correction_request', 'refresh_token', 'social_unlink_job',
                                         'admin_notification_event', 'admin_notification', 'admin_notification_email_job', 'place_view_day', 'place_view_receipt')
                    """)) {
                rows.next();assertThat(rows.getInt(1)).isEqualTo(9);
            }
            try(var rows=statement.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='place_error_report'")) {
                rows.next();assertThat(rows.getInt(1)).isZero();
            }
            try (var rows = statement.executeQuery("""
                    SELECT photo.url, photo.license_type FROM place_representative_image photo
                    JOIN place p ON p.place_id=photo.place_id
                    WHERE p.name='강촌레일파크(김유정레일바이크)'
                    """)) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).endsWith("/4132033_image2_1.jpg");
                assertThat(rows.getString(2)).isEqualTo("Type1");
                assertThat(rows.next()).isFalse();
            }
            try (var rows = statement.executeQuery("""
                    SELECT duplicate.publish_status, canonical.publish_status, image.license_type
                    FROM place_duplicate_alias a
                    JOIN place duplicate ON duplicate.place_id=a.duplicate_place_id
                    JOIN place canonical ON canonical.place_id=a.canonical_place_id
                    JOIN place_representative_image image ON image.place_id=canonical.place_id
                    WHERE duplicate.name='강동 워터파크 (구 블루원)' AND canonical.name='강동 워터파크'
                    """)) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getInt(1)).isEqualTo(2);
                assertThat(rows.getInt(2)).isEqualTo(1);
                assertThat(rows.getString(3)).isEqualTo("Type3");
                assertThat(rows.next()).isFalse();
            }
            try (var rows = statement.executeQuery("""
                    SELECT COUNT(*) FROM place p WHERE p.publish_status=1
                    AND EXISTS (SELECT 1 FROM source_record s WHERE s.place_id=p.place_id
                      AND s.usage_terms_memo='Local demo import. Current operation and public access are unverified.')
                    AND NOT EXISTS (SELECT 1 FROM source_record s WHERE s.place_id=p.place_id
                      AND s.type='OFFICIAL' AND s.verified_at IS NOT NULL AND s.verified_at<=CURRENT_TIMESTAMP
                      AND s.url REGEXP '^https://[^/@ ]+([/?#]|$)'
                      AND (FIND_IN_SET('name',s.verified_fields) OR FIND_IN_SET('address',s.verified_fields)
                         OR FIND_IN_SET('coordinates',s.verified_fields)))
                    """)) {
                rows.next();
                System.out.printf("V36 격리 DB에서 기본 정보 검수 대기인 공개 장소 %d곳%n", rows.getLong(1));
            }
            try (var rows = statement.executeQuery("""
                    SELECT COUNT(*) FROM place_price pp JOIN place p ON p.place_id=pp.place_id
                    WHERE p.name='경주루지월드' AND pp.source_url='https://gyeongju-luge.kr/Usagefee'
                      AND pp.use_count=2 AND pp.amount_krw=27000 AND pp.verification_status='VERIFIED'
                      AND pp.checked_at IS NOT NULL AND pp.review_due_at > pp.checked_at
                    """)) {
                rows.next();
                assertThat(rows.getLong(1)).isEqualTo(1);
            }
            try(var rows=statement.executeQuery("SELECT COUNT(*) FROM place_detail_fact WHERE evidence_key IS NOT NULL")) {
                rows.next();assertThat(rows.getLong(1)).isPositive();
            }
        }
    }
}
