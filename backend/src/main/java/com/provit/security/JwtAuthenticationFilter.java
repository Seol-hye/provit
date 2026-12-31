package com.provit.security;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.util.function.SingletonSupplier;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.provit.common.auth.AuthCookieService;
import com.provit.dto.auth.UserDTO;
import com.provit.util.jwt.JwtProvider;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * HttpOnly 쿠키의 Access Token을 확인해 로그인 회원을 SecurityContext에 등록한다.
 * 토큰 확인에는 DB 조회가 필요하므로, 로그인 정보를 실제로 사용하는 요청에서만 확인한다.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;
    private final AuthCookieService authCookieService;
    private final HandlerExceptionResolver exceptionResolver;

    public JwtAuthenticationFilter(JwtProvider jwtProvider, AuthCookieService authCookieService,
            HandlerExceptionResolver exceptionResolver) {
        this.jwtProvider = jwtProvider;
        this.authCookieService = authCookieService;
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        SecurityContextHolder.setDeferredContext(SingletonSupplier.of(() -> authenticate(request)));
        try {
            chain.doFilter(request, response);
        } catch (RuntimeException exception) {
            // 토큰을 확인하다가 DB 오류가 나면 컨트롤러에서 난 오류와 같은 형식으로 응답한다.
            if (response.isCommitted() || exceptionResolver.resolveException(request, response, null, exception) == null) {
                throw exception;
            }
        }
    }

    private SecurityContext authenticate(HttpServletRequest request) {
        UserDTO user = authCookieService.getAccessToken(request).map(jwtProvider::getAuthenticatedUser).orElse(null);
        if (user == null) {
            return new SecurityContextImpl();
        }
        var principal = new ProvitUserDetails(user);
        return new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }
}
