package com.provit.config;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

import java.text.SimpleDateFormat;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.provit.common.auth.AuthCookieService;
import com.provit.security.JwtAuthenticationFilter;
import com.provit.security.ProvitUserDetails;
import com.provit.security.ProvitUserDetailsService;
import com.provit.security.SecurityErrorHandler;
import com.provit.util.jwt.JwtProvider;

/**
 * API별 접근 권한과 로그인 방식 설정
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtProvider jwtProvider,
            AuthCookieService authCookieService, SecurityErrorHandler errorHandler,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        // 관리자 전용
                        .requestMatchers(path("/api/admin/**"), path(POST, "/api/recruitment/sync"),
                                path(POST, "/api/recruitment/expire")).hasRole("ADMIN")

                        // 로그인 없이 볼 수 있는 조회 API
                        .requestMatchers(path(GET, "/api/interview/availability")).permitAll()
                        .requestMatchers(path(GET, "/api/community/posts/me")).authenticated()
                        .requestMatchers(path(GET, "/api/community/posts"), path(GET, "/api/community/posts/{postNum}"),
                                path(GET, "/api/community/posts/{postNum}/comments"),
                                path(GET, "/api/studies"), path(GET, "/api/studies/{studyNum}/members")).permitAll()

                        // 로그인한 회원 전용
                        .requestMatchers(path("/api/auth/me"), path("/api/community/**"), path("/api/studies/**"),
                                path("/api/documents/**"), path("/api/document-reviews/**"), path("/api/interview/**"),
                                path("/api/upload/**"), path(POST, "/api/recruitment/{recruitmentNum}/scrap")).authenticated()

                        // 로그인·회원가입, 채용공고, 직군, 운세, 공개 이미지, 존재하지 않는 주소(404)
                        .anyRequest().permitAll())
                .addFilterBefore(new JwtAuthenticationFilter(jwtProvider, authCookieService, exceptionResolver),
                        UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(errors -> errors.authenticationEntryPoint(errorHandler).accessDeniedHandler(errorHandler))
                .cors(Customizer.withDefaults())
                // 로그인 상태를 세션에 저장하지 않고 JWT 쿠키로 확인한다.
                // (STATELESS로 설정하면 세션 필터가 공개 API에서도 매번 회원을 조회하므로 세션 관리를 끈다)
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .sessionManagement(AbstractHttpConfigurer::disable)
                // Spring MVC가 응답을 보낸 뒤 request.getUserPrincipal()로 회원을 다시 조회하지 않도록 한다.
                .servletApi(AbstractHttpConfigurer::disable)
                // 인증 쿠키가 SameSite=Lax라서 다른 사이트의 POST/PUT/DELETE 요청에는 전송되지 않는다.
                .csrf(AbstractHttpConfigurer::disable)
                // 로그인과 로그아웃은 AuthController의 API를 사용한다.
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                // 캐시 헤더는 필요한 API에서 직접 지정한다. (공개 이미지까지 매번 다시 받지 않도록)
                .headers(headers -> headers.cacheControl(cache -> cache.disable()))
                .build();
    }

    /** 이메일·비밀번호 로그인. 정지된 계정은 비밀번호를 확인하기 전에 차단한다. */
    @Bean
    public AuthenticationManager authenticationManager(ProvitUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        var provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setPreAuthenticationChecks(user -> {
            if (!user.isAccountNonLocked()) {
                var blockedDate = ((ProvitUserDetails) user).getUser().getBlockedDate();
                throw new LockedException("관리자에 의해 정지된 계정입니다. (정지 해제일: "
                        + new SimpleDateFormat("yyyy년 MM월 dd일").format(blockedDate) + ")");
            }
        });
        return new ProviderManager(provider);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        var cors = new CorsConfiguration();
        cors.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*", "http://192.168.*:*",
                "https://*.ngrok-free.app", "https://*.ngrok-free.dev", "https://*.ngrok.io",
                "https://*.trycloudflare.com"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    /** 업로드한 원본 파일명에 들어 있을 수 있는 %와 ;를 주소에서 허용한다. */
    @Bean
    public StrictHttpFirewall httpFirewall() {
        var firewall = new StrictHttpFirewall();
        firewall.setAllowUrlEncodedPercent(true);
        firewall.setAllowSemicolon(true);
        return firewall;
    }

    private static RequestMatcher path(String pattern) {
        return PathPatternRequestMatcher.withDefaults().matcher(pattern);
    }

    private static RequestMatcher path(HttpMethod method, String pattern) {
        return PathPatternRequestMatcher.withDefaults().matcher(method, pattern);
    }
}
