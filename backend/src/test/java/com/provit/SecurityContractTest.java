package com.provit;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.provit.service.auth.MailService;
import com.provit.service.recruitment.RecruitmentService;
import com.provit.util.jwt.JwtProvider;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Spring Security로 바꾸기 전에 기록한 응답(security-contract.txt)과 지금 응답이 같은지 비교한다.
 * 서버에 등록된 모든 API를 로그인 상태별로 호출하므로, 새 API를 추가하면 이 테스트가 실패해 접근 권한을 확인하게 된다.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "local.postgres.data-dir=", "local.postgres.port=0", "jwt.secret=" + SecurityContractTest.SECRET })
@ActiveProfiles("local")
class SecurityContractTest {

    static final String SECRET = "security-contract-test-secret-key-0123456789";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    private static final String PASSWORD = "Contract-1!";
    private static final long USER = 9001, ADMIN = 9002, BLOCKED = 9003, DELETED = 9004;

    @TempDir static Path files;
    @MockitoBean RecruitmentService recruitmentService;
    @MockitoBean MailService mailService;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtProvider jwt;
    @Autowired ObjectMapper mapper;
    @Value("${local.server.port}") int port;

    private final HttpClient http = HttpClient.newHttpClient();
    private final List<String> lines = new ArrayList<>();

    @DynamicPropertySource
    static void uploadPaths(DynamicPropertyRegistry registry) {
        registry.add("file.upload.base-dir", () -> files.resolve("public").toString().replace('\\', '/'));
        registry.add("portfolio.upload.path", () -> files.resolve("private").toString().replace('\\', '/'));
    }

    @BeforeEach
    void users() {
        jdbc.update("DELETE FROM T_USER WHERE USER_NUM >= 9001");
        String password = new BCryptPasswordEncoder(4).encode(PASSWORD);
        user(USER, "USER", password);
        user(ADMIN, "ADMIN", password);
        user(BLOCKED, "USER", password);
        user(DELETED, "USER", password);
        jdbc.update("UPDATE T_USER SET BLOCKED_DATE = TIMESTAMP '2099-12-31 00:00:00' WHERE USER_NUM = ?", BLOCKED);
        jdbc.update("UPDATE T_USER SET USER_IS_DELETED = 1 WHERE USER_NUM = ?", DELETED);
    }

    private void user(long number, String type, String password) {
        jdbc.update("""
                INSERT INTO T_USER (USER_NUM, USER_NAME, USER_NICKNAME, USER_EMAIL, USER_PW, USER_TYPE)
                VALUES (?, '계약', ?, ?, ?, ?)""", number, "contract" + number, email(number), password, type);
    }

    @Test
    void everyApiAnswersAsRecorded() throws Exception {
        var endpoints = new TreeSet<String>();
        mappings.getHandlerMethods().forEach((info, method) -> {
            if (method.getBeanType().getName().startsWith("com.provit.")) {
                info.getPathPatternsCondition().getPatternValues().forEach(path -> info.getMethodsCondition().getMethods()
                        .forEach(verb -> endpoints.add(verb + " " + path)));
            }
        });

        var identities = new LinkedHashMap<String, String>();
        identities.put("비로그인", null);
        identities.put("위조", "not-a-jwt");
        identities.put("만료", token(USER, "access", 0, -1000));
        identities.put("이전버전", token(USER, "access", 5, 60_000));
        identities.put("리프레시토큰", token(USER, "refresh", 0, 60_000));
        identities.put("탈퇴회원", token(DELETED, "access", 0, 60_000));
        identities.put("정지회원", token(BLOCKED, "access", 0, 60_000));
        identities.put("회원", token(USER, "access", 0, 60_000));
        identities.put("관리자", jwt.createToken(ADMIN));

        for (String endpoint : endpoints) {
            for (var identity : identities.entrySet()) {
                String[] parts = endpoint.split(" ");
                String path = parts[1].replace("{category}", "post").replaceAll("\\{[^}]+}", "999999");
                String query = switch (path) {
                    case "/api/auth/check-email" -> "?email=free@example.com";
                    case "/api/auth/check-nickname" -> "?nickname=free";
                    default -> "";
                };
                record(identity.getKey() + " " + endpoint, call(parts[0], path + query, identity.getValue()));
            }
        }
        compare("security-contract.txt");
    }

    @Test
    void loginFlowAnswersAsRecorded() throws Exception {
        for (var attempt : new String[][] { { "성공", email(USER), PASSWORD }, { "대문자 이메일", email(USER).toUpperCase(), PASSWORD },
                { "틀린 비밀번호", email(USER), "Wrong-1!" }, { "없는 회원", "none@example.com", PASSWORD },
                { "탈퇴", email(DELETED), PASSWORD }, { "정지", email(BLOCKED), PASSWORD },
                { "정지+틀린 비밀번호", email(BLOCKED), "Wrong-1!" }, { "빈 비밀번호", email(USER), "" },
                { "이메일 형식", "none", PASSWORD } }) {
            record("로그인 " + attempt[0], send("POST", "/api/auth/login", null,
                    mapper.writeValueAsString(Map.of("userEmail", attempt[1], "userPw", attempt[2]))));
        }

        var login = send("POST", "/api/auth/login", null,
                mapper.writeValueAsString(Map.of("userEmail", email(USER), "userPw", PASSWORD)));
        String access = cookie(login, "provit_access"), refresh = cookie(login, "provit_refresh");
        record("내 정보", send("GET", "/api/auth/me", access, null));
        var refreshed = send("POST", "/api/auth/refresh", refresh, null);
        record("재발급", refreshed);
        record("재발급에 쓴 토큰 재사용", send("POST", "/api/auth/refresh", refresh, null));
        record("재발급 토큰으로 내 정보", send("GET", "/api/auth/me", cookie(refreshed, "provit_access"), null));
        record("비밀번호 변경", send("PATCH", "/api/auth/me", access, mapper.writeValueAsString(Map.of("currentPassword",
                PASSWORD, "newPassword", "Changed-1!", "newPasswordConfirm", "Changed-1!"))));
        record("변경 전 토큰", send("GET", "/api/auth/me", access, null));
        login = send("POST", "/api/auth/login", null,
                mapper.writeValueAsString(Map.of("userEmail", email(USER), "userPw", "Changed-1!")));
        record("새 비밀번호 로그인", login);
        record("로그아웃", send("POST", "/api/auth/logout", cookie(login, "provit_refresh"), null));
        record("로그아웃 뒤 재발급", send("POST", "/api/auth/refresh", cookie(login, "provit_refresh"), null));
        record("탈퇴", send("DELETE", "/api/auth/me", cookie(login, "provit_access"), "{\"currentPassword\":\"Changed-1!\"}"));
        record("탈퇴 뒤 내 정보", send("GET", "/api/auth/me", cookie(login, "provit_access"), null));

        // 웹 설정
        Files.write(Files.createDirectories(files.resolve("public/post_uploadfile")).resolve("1_100% 사진.png"), new byte[] { 1 });
        Files.write(files.resolve("public/post_uploadfile/1_a;b.png"), new byte[] { 1 });
        for (String path : List.of("/api/none", "/none", "/", "/login", "/logout", "/uploads/portfolio_uploadfile/1.pdf",
                "/uploads/post_uploadfile/1_100%25%20%EC%82%AC%EC%A7%84.png",
                "/uploads/post_uploadfile/1_a%3Bb.png")) {
            record("주소 " + path, send("GET", path, null, null));
        }
        for (String origin : List.of("http://localhost:5173", "https://a.trycloudflare.com", "https://example.com")) {
            record("CORS " + origin, http.send(request("GET", "/api/studies", null).header("Origin", origin).build(), BodyHandlers.ofString()));
            for (String method : List.of("PATCH", "TRACE")) {
                record("CORS 사전 요청 " + method + " " + origin, http.send(request("OPTIONS", "/api/auth/me", null)
                        .header("Origin", origin).header("Access-Control-Request-Method", method)
                        .header("Access-Control-Request-Headers", "content-type").build(), BodyHandlers.ofString()));
            }
        }
        compare("security-login-contract.txt");
    }

    /** 권한은 토큰이 아니라 DB의 현재 회원 정보로 확인한다. */
    @Test
    void roleChangesApplyToTokensAlreadyIssued() throws Exception {
        String admin = "provit_access=" + jwt.createToken(ADMIN), user = "provit_access=" + jwt.createToken(USER);
        jdbc.update("UPDATE T_USER SET USER_TYPE = 'USER' WHERE USER_NUM = ?", ADMIN);
        jdbc.update("UPDATE T_USER SET USER_TYPE = 'ADMIN' WHERE USER_NUM = ?", USER);
        for (String path : List.of("/api/recruitment/expire", "/api/recruitment/sync")) {
            assertThat(send("POST", path, admin, null).statusCode()).isEqualTo(403);
            assertThat(send("POST", path, user, null).statusCode()).isEqualTo(200);
        }
        assertThat(send("GET", "/api/admin/users", admin, null).statusCode()).isEqualTo(403);
        assertThat(send("GET", "/api/admin/users", user, null).statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> call(String method, String path, String token) throws Exception {
        if (method.equals("POST") && (path.equals("/api/documents/portfolios") || path.startsWith("/api/upload/"))) {
            String body = "--x\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.png\"\r\n"
                    + "Content-Type: image/png\r\n\r\nx\r\n--x--\r\n";
            return http.send(request(method, path, token == null ? null : "provit_access=" + token)
                    .header("Content-Type", "multipart/form-data; boundary=x")
                    .method(method, BodyPublishers.ofString(body)).build(), BodyHandlers.ofString());
        }
        return send(method, path, token == null ? null : "provit_access=" + token, method.equals("GET") ? null : "{}");
    }

    private HttpResponse<String> send(String method, String path, String cookie, String body) throws Exception {
        var request = request(method, path, cookie);
        if (body != null) {
            request.header("Content-Type", "application/json").method(method, BodyPublishers.ofString(body));
        }
        return http.send(request.build(), BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String method, String path, String cookie) {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, BodyPublishers.noBody());
        return cookie == null ? request : request.header("Cookie", cookie);
    }

    private static String cookie(HttpResponse<?> response, String name) {
        return response.headers().allValues("Set-Cookie").stream().filter(value -> value.startsWith(name + "="))
                .map(value -> value.split(";")[0]).findFirst().orElseThrow();
    }

    /** 상태 코드, 응답 코드, 오류 내용과 동작에 영향을 주는 헤더를 기록한다. 성공 데이터의 내용은 DAO 테스트에서 비교한다. */
    private void record(String name, HttpResponse<String> response) throws Exception {
        String body = response.body();
        if (body.startsWith("{")) {
            var json = mapper.readTree(body);
            var data = json.path("data");
            body = json.has("responseCode") ? json.path("responseCode").path("code") + " "
                    + (data.isContainerNode() ? "{" + String.join(",", names(data)) + "}" : data) : body.replaceAll("\\d{10,}", "N");
        }
        var headers = new StringBuilder();
        for (String header : List.of("Content-Type", "Cache-Control", "Set-Cookie", "Location", "WWW-Authenticate",
                "Access-Control-Allow-Origin", "Access-Control-Allow-Methods", "Access-Control-Allow-Headers",
                "Access-Control-Allow-Credentials", "Access-Control-Max-Age")) {
            for (String value : response.headers().allValues(header)) {
                headers.append(" | ").append(header).append(": ")
                        .append(value.replaceAll("=eyJ[^;]+", "=JWT").replaceAll("Expires=[^;]+", "Expires=T"));
            }
        }
        lines.add(name + " -> " + response.statusCode() + " " + body + headers);
    }

    private static List<String> names(com.fasterxml.jackson.databind.JsonNode node) {
        var names = new ArrayList<String>();
        node.fieldNames().forEachRemaining(names::add);
        names.sort(null); // Map.of로 만든 응답은 실행할 때마다 필드 순서가 바뀐다.
        return names;
    }

    private void compare(String file) throws Exception {
        String record = System.getProperty("provit.security.record");
        if (record != null) {
            Files.write(Path.of(record, file), lines);
            return;
        }
        assertThat(lines).containsExactlyElementsOf(new ClassPathResource(file)
                .getContentAsString(StandardCharsets.UTF_8).lines().toList());
    }

    private static String email(long number) {
        return "contract" + number + "@example.com";
    }

    private static String token(long userNum, String type, int version, long expiresIn) {
        return Jwts.builder().subject(String.valueOf(userNum)).claim("role", "USER").claim("tokenType", type)
                .claim("tokenVersion", version).expiration(new Date(System.currentTimeMillis() + expiresIn))
                .signWith(KEY).compact();
    }
}
