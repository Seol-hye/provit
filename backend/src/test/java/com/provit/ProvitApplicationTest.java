package com.provit;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.provit.dto.auth.UserDTO;
import com.provit.service.recruitment.RecruitmentService;
import com.provit.util.jwt.JwtProvider;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Table;

/**
 * DB 없이 실제 애플리케이션과 내장 Tomcat을 띄워 부트 설정을 검증한다.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "jwt.secret=test-only-secret-test-only-secret-1234",
        "db.url=jdbc:postgresql://localhost:1/none",
        "db.minIdle=0",
        "spring.datasource.hikari.connection-timeout=250" })
class ProvitApplicationTest {

    @TempDir static Path files;

    // 기동 시 실제 채용공고 수집이 실행되지 않도록 대체
    @MockitoBean RecruitmentService recruitmentService;

    @Autowired TestRestTemplate http;
    @Autowired ObjectMapper objectMapper;
    @Autowired JwtProvider jwt;
    @Autowired EntityManagerFactory entityManagerFactory;

    @DynamicPropertySource
    static void uploadPaths(DynamicPropertyRegistry registry) {
        registry.add("file.upload.base-dir", () -> files.resolve("public").toString().replace('\\', '/'));
        registry.add("portfolio.upload.path", () -> files.resolve("private").toString().replace('\\', '/'));
    }

    @Test
    void jpaStartsWithoutDatabaseAndMapsEveryTable() throws Exception {
        String schema = new ClassPathResource("sql_query/schema.sql").getContentAsString(StandardCharsets.UTF_8);
        var tables = Pattern.compile("CREATE TABLE (\\w+)").matcher(schema).results().map(match -> match.group(1)).toList();
        var mapped = entityManagerFactory.getMetamodel().getEntities().stream()
                .map(entity -> entity.getJavaType().getAnnotation(Table.class).name()).toList();
        assertThat(mapped).containsExactlyInAnyOrderElementsOf(tables);
    }

    @Test
    void datesWithoutFormatStayNumeric() throws Exception {
        assertThat(objectMapper.writeValueAsString(Map.of("date", new Date(1000)))).isEqualTo("{\"date\":1000}");
    }

    @Test
    void unknownUrlsReturn404() {
        assertThat(http.getForEntity("/api/does-not-exist", String.class).getStatusCode().value()).isEqualTo(404);
        assertThat(http.getForEntity("/uploads/post_uploadfile/none.png", String.class).getStatusCode().value()).isEqualTo(404);
        assertThat(http.getForEntity("/uploads/portfolio_uploadfile/1.pdf", String.class).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void databaseFailureWhileCheckingLoginKeepsErrorFormatAndPublicApisWorking() {
        var headers = new HttpHeaders();
        headers.add(HttpHeaders.COOKIE, "provit_access=" + jwt.createToken(UserDTO.builder().userNum(1L).build()));
        var me = http.exchange("/api/auth/me", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(me.getStatusCode().value()).isEqualTo(500);
        assertThat(me.getBody()).contains("\"code\":221");
        var publicApi = http.exchange("/api/interview/availability", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(publicApi.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void uploadedImagesAreServed() throws Exception {
        Files.write(Files.createDirectories(files.resolve("public/post_uploadfile")).resolve("a.png"), new byte[] { 1, 2 });
        assertThat(http.getForObject("/uploads/post_uploadfile/a.png", byte[].class)).containsExactly(1, 2);
    }

    @Test
    void corsAllowsOnlyConfiguredOrigins() {
        assertThat(preflight("http://localhost:5173").getHeaders().getAccessControlAllowOrigin())
                .isEqualTo("http://localhost:5173");
        assertThat(preflight("https://example.com").getStatusCode().value()).isEqualTo(403);
    }

    private ResponseEntity<String> preflight(String origin) {
        var headers = new HttpHeaders();
        headers.setOrigin(origin);
        headers.setAccessControlRequestMethod(HttpMethod.PATCH);
        return http.exchange("/api/auth/me", HttpMethod.OPTIONS, new HttpEntity<>(headers), String.class);
    }
}
