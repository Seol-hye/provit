package com.provit.config;

import java.io.IOException;
import java.nio.file.Path;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.zaxxer.hikari.HikariDataSource;

/**
 * local 프로필 전용: 내장 PostgreSQL을 실행하고, 비어 있으면 테이블과 기본 데이터를 만든다.
 */
@Configuration
@Profile("local")
public class LocalDatabaseConfig {

    @Bean
    LocalPostgres localPostgres(@Value("${local.postgres.data-dir}") String dataDirectory,
            @Value("${local.postgres.port}") int port) throws IOException {
        return new LocalPostgres(dataDirectory.isBlank() ? null : Path.of(dataDirectory), port);
    }

    @Bean
    HikariDataSource dataSource(LocalPostgres postgres) {
        var dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(postgres.url("postgres"));
        dataSource.setUsername("postgres");
        return dataSource;
    }

    @Bean
    static DataSourceInitializer localDatabaseInitializer(DataSource dataSource) {
        var initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        initializer.setEnabled(Boolean.TRUE.equals(
                new JdbcTemplate(dataSource).queryForObject("SELECT TO_REGCLASS('t_occupation') IS NULL", Boolean.class)));

        var populator = new ResourceDatabasePopulator(
                new ClassPathResource("sql_query/schema.sql"),
                new ClassPathResource("sql_query/seed_saramin_jobs.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        initializer.setDatabasePopulator(populator);
        return initializer;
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
}
