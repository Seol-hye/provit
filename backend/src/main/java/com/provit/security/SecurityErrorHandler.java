package com.provit.security;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.provit.common.ResponseCode;
import com.provit.common.auth.AuthCookieService;
import com.provit.dto.response.ApiResponse;
import com.provit.util.jwt.JwtProvider;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인하지 않았거나(AuthenticationEntryPoint) 권한이 없을 때(AccessDeniedHandler)의 응답을 만든다.
 * 화면이 API마다 다른 상태 코드와 메시지를 사용하고 있어 기존 응답을 그대로 유지한다.
 */
@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final PathPattern ME = pattern("/api/auth/me");
    private static final PathPattern COMMUNITY = pattern("/api/community/**");
    private static final PathPattern STUDIES = pattern("/api/studies/**");
    private static final PathPattern ADMIN_REPORTS = pattern("/api/admin/reports/**");
    private static final PathPattern ADMIN = pattern("/api/admin/**");
    private static final PathPattern RECRUITMENT_SYNC = pattern("/api/recruitment/sync");
    private static final PathPattern RECRUITMENT_EXPIRE = pattern("/api/recruitment/expire");
    private static final PathPattern PORTFOLIO_FILE = pattern("/api/documents/portfolios/{portfolioNum}/file");
    private static final PathPattern MAIN_RESUME = pattern("/api/documents/main-resume");
    private static final PathPattern DOCUMENT_REVIEWS = pattern("/api/document-reviews/**");

    private final ObjectMapper objectMapper;
    private final JwtProvider jwtProvider;
    private final AuthCookieService authCookieService;

    public SecurityErrorHandler(ObjectMapper objectMapper, JwtProvider jwtProvider, AuthCookieService authCookieService) {
        this.objectMapper = objectMapper;
        this.jwtProvider = jwtProvider;
        this.authCookieService = authCookieService;
    }

    /** 관리자 API에 관리자가 아닌 회원이 접근한 경우. 비로그인과 같은 응답을 사용한다. */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException {
        respond(request, response);
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        respond(request, response);
    }

    private void respond(HttpServletRequest request, HttpServletResponse response) throws IOException {
        var path = PathContainer.parsePath(request.getRequestURI().substring(request.getContextPath().length()));

        if (ME.matches(path)) {
            response.addHeader(HttpHeaders.SET_COOKIE, authCookieService.clearAccessTokenCookie().toString());
            write(response, HttpStatus.UNAUTHORIZED, tokenError(request), null);
        } else if (COMMUNITY.matches(path) || STUDIES.matches(path)) {
            write(response, HttpStatus.OK, ResponseCode.AUTH_UNAUTHORIZED, null);
        } else if (ADMIN_REPORTS.matches(path)) {
            write(response, HttpStatus.OK, ResponseCode.AUTH_UNAUTHORIZED, "관리자 권한이 없습니다.");
        } else if (ADMIN.matches(path)) {
            write(response, HttpStatus.FORBIDDEN, ResponseCode.AUTH_FORBIDDEN, "관리자 권한이 없습니다.");
        } else if (RECRUITMENT_SYNC.matches(path) || RECRUITMENT_EXPIRE.matches(path)) {
            write(response, HttpStatus.FORBIDDEN, ResponseCode.AUTH_UNAUTHORIZED, "관리자(ADMIN) 권한이 필요한 요청입니다.");
        } else if (PORTFOLIO_FILE.matches(path)) {
            // PDF 다운로드 API는 JSON 본문 없이 상태 코드만 보낸다.
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
        } else {
            if (MAIN_RESUME.matches(path) || DOCUMENT_REVIEWS.matches(path)) {
                response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            }
            write(response, HttpStatus.UNAUTHORIZED, ResponseCode.AUTH_UNAUTHORIZED, null);
        }
    }

    private ResponseCode tokenError(HttpServletRequest request) {
        return authCookieService.getAccessToken(request)
                .map(token -> jwtProvider.isTokenExpired(token) ? ResponseCode.AUTH_TOKEN_EXPIRED : ResponseCode.AUTH_TOKEN_INVALID)
                .orElse(ResponseCode.AUTH_UNAUTHORIZED);
    }

    private void write(HttpServletResponse response, HttpStatus status, ResponseCode code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getOutputStream(), new ApiResponse<>(code, message));
    }

    private static PathPattern pattern(String path) {
        return PathPatternParser.defaultInstance.parse(path);
    }
}
