package com.provit.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.sql.DataSource;

import org.apache.ibatis.mapping.DatabaseIdProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * local 프로필 전용: 기존 Oracle 스크립트로 내장 DB(H2)를 처음 한 번 구성한다.
 */
@Configuration
@Profile("local")
public class LocalDatabaseConfig {

    @Bean
    static DataSourceInitializer localDatabaseInitializer(DataSource dataSource) throws IOException {
        var initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        Integer tables = new JdbcTemplate(dataSource).queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'T_REPORT'", Integer.class);
        initializer.setEnabled(tables == null || tables == 0);

        var populator = new ResourceDatabasePopulator(
                new ByteArrayResource(h2Schema().getBytes(StandardCharsets.UTF_8)),
                new ClassPathResource("sql_query/seed_saramin_jobs.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        initializer.setDatabasePopulator(populator);
        return initializer;
    }

    /** 매퍼에서 databaseId="h2"로 표시한 SQL을 선택하게 한다. */
    @Bean
    DatabaseIdProvider databaseIdProvider() {
        return dataSource -> "h2";
    }

    @Bean
    @DependsOnDatabaseInitialization
    ApplicationRunner localDemoUser(DataSource dataSource, PasswordEncoder passwordEncoder,
            @Value("${local.demo.email}") String email, @Value("${local.demo.password}") String password) {
        return args -> {
            var jdbc = new JdbcTemplate(dataSource);
            Integer users = jdbc.queryForObject("SELECT COUNT(*) FROM T_USER WHERE USER_EMAIL = ?", Integer.class, email);
            if (users != null && users == 0) {
                jdbc.update("INSERT INTO T_USER (USER_NAME, USER_NICKNAME, USER_BIRTH_DATE, USER_EMAIL, USER_PW)"
                        + " VALUES ('체험회원', '체험회원', DATE '2000-01-01', ?, ?)", email, passwordEncoder.encode(password));
            }
        };
    }

    /** H2가 지원하지 않는 Oracle 문법(함수 기반 인덱스, IS JSON STRICT, POSIX 문자 클래스)만 바꾼다. */
    private static String h2Schema() throws IOException {
        String sql = new ClassPathResource("sql_query/schema.sql").getContentAsString(StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        sql = replace(sql, "IS JSON STRICT", "IS JSON");
        sql = replace(sql, "'[^[:space:]]'", "'\\S'");
        sql = replace(sql, "CREATE UNIQUE INDEX UQ_T_USER_ACTIVE_NICKNAME\n"
                + "ON T_USER (CASE WHEN USER_IS_DELETED = 0 THEN USER_NICKNAME END);",
                "ALTER TABLE T_USER ADD ACTIVE_NICKNAME VARCHAR2(100)"
                        + " GENERATED ALWAYS AS (CASE WHEN USER_IS_DELETED = 0 THEN USER_NICKNAME END);\n"
                        + "CREATE UNIQUE INDEX UQ_T_USER_ACTIVE_NICKNAME ON T_USER(ACTIVE_NICKNAME);");
        sql = replace(sql, "CREATE UNIQUE INDEX UQ_REVIEW_USER_REQUEST ON T_DOCUMENT_REVIEW(\n"
                + "    CASE WHEN REQUEST_ID IS NOT NULL THEN USER_NUM END, REQUEST_ID\n);",
                "ALTER TABLE T_DOCUMENT_REVIEW ADD REQUEST_USER_NUM NUMBER(9)"
                        + " GENERATED ALWAYS AS (CASE WHEN REQUEST_ID IS NOT NULL THEN USER_NUM END);\n"
                        + "CREATE UNIQUE INDEX UQ_REVIEW_USER_REQUEST ON T_DOCUMENT_REVIEW(REQUEST_USER_NUM, REQUEST_ID);");
        sql = "CREATE ALIAS TO_NUMBER FOR \"java.lang.Long.valueOf(java.lang.String)\";\n" + sql;
        return replace(sql, "CREATE UNIQUE INDEX UQ_REVIEW_STR_ORDER ON T_REVIEW_STRENGTH(REVIEW_NUM, NVL(REVIEW_DOCUMENT_NUM, 0), DISPLAY_ORDER);",
                "ALTER TABLE T_REVIEW_STRENGTH ADD ORDER_DOCUMENT_NUM NUMBER(18)"
                        + " GENERATED ALWAYS AS (NVL(REVIEW_DOCUMENT_NUM, 0));\n"
                        + "CREATE UNIQUE INDEX UQ_REVIEW_STR_ORDER ON T_REVIEW_STRENGTH(REVIEW_NUM, ORDER_DOCUMENT_NUM, DISPLAY_ORDER);");
    }

    private static String replace(String sql, String oracle, String h2) {
        if (!sql.contains(oracle)) {
            throw new IllegalStateException("schema.sql이 변경되어 내장 DB용 변환 규칙을 수정해야 합니다: " + oracle);
        }
        return sql.replace(oracle, h2);
    }
}
