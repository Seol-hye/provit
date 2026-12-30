package com.provit;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.provit.service.recruitment.RecruitmentService;

/** Oracle 없이 local 프로필로 로그인과 모든 매퍼 SQL이 동작하는지 검증한다. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:local-test;MODE=Oracle;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
@ActiveProfiles("local")
class LocalProfileTest {

    @TempDir static Path files;
    @MockitoBean RecruitmentService recruitmentService;
    @Autowired TestRestTemplate http;
    @Autowired SqlSessionFactory sqlSessionFactory;
    @Autowired DataSource dataSource;
    @Value("${local.demo.email}") String email;
    @Value("${local.demo.password}") String password;

    @DynamicPropertySource
    static void uploadPaths(DynamicPropertyRegistry registry) {
        registry.add("file.upload.base-dir", () -> files.resolve("public").toString().replace('\\', '/'));
        registry.add("portfolio.upload.path", () -> files.resolve("private").toString().replace('\\', '/'));
    }

    @Test
    void demoUserCanLogInAndOpenMemberApis() {
        var login = http.postForEntity("/api/auth/login", Map.of("userEmail", email, "userPw", password), String.class);
        assertThat(login.getStatusCode().value()).as(login.getBody()).isEqualTo(200);

        var headers = new HttpHeaders();
        headers.add(HttpHeaders.COOKIE, String.join("; ", login.getHeaders().get(HttpHeaders.SET_COOKIE).stream()
                .map(cookie -> cookie.split(";")[0]).toList()));
        for (String path : List.of("/api/auth/me", "/api/documents/resumes", "/api/documents/cover-letters",
                "/api/documents/portfolios", "/api/document-reviews", "/api/interview/results", "/api/interview/documents",
                "/api/community/posts", "/api/community/posts/me", "/api/community/posts/popular", "/api/studies",
                "/api/community/comments/me", "/api/occupation", "/api/fortune/today")) {
            var response = http.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            assertThat(response.getStatusCode().value()).as(path + " " + response.getBody()).isEqualTo(200);
        }
    }

    @Test
    void everyMapperStatementCompiles() throws Exception {
        List<String> failures = new ArrayList<>();
        var statements = new java.util.HashSet<MappedStatement>();
        for (Object item : sqlSessionFactory.getConfiguration().getMappedStatements())
            if (item instanceof MappedStatement statement) statements.add(statement);
        try (var connection = dataSource.getConnection()) {
            for (MappedStatement statement : statements) {
                try {
                    connection.prepareStatement(statement.getBoundSql(new AnyParameters()).getSql()).close();
                } catch (Exception exception) {
                    failures.add(statement.getId() + ": " + exception.getMessage().replaceAll("\\s+", " "));
                }
            }
        }
        assertThat(statements).hasSizeGreaterThan(50);
        assertThat(failures).isEmpty();
    }

    /** 동적 SQL의 조건이 채워지도록 모든 이름에 값을 돌려준다. */
    private static class AnyParameters extends AbstractMap<String, Object> {
        @Override public boolean containsKey(Object key) { return true; }
        @Override public Object get(Object key) {
            String name = String.valueOf(key);
            return name.matches("(?i).*(list|codes|nums|ids|locations|keywords|names|items)$") ? List.of("1") : "1";
        }
        @Override public Set<Entry<String, Object>> entrySet() { return Set.of(); }
    }
}
