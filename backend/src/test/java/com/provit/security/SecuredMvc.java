package com.provit.security;

import org.springframework.mock.web.MockServletContext;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.provit.common.GlobalExceptionHandler;
import com.provit.common.auth.AuthCookieService;
import com.provit.config.SecurityConfig;
import com.provit.dao.auth.UserDAO;
import com.provit.util.jwt.JwtProvider;

import jakarta.servlet.Filter;

/** 실제 SecurityConfig의 접근 권한을 적용해 컨트롤러 하나를 테스트한다. */
public final class SecuredMvc {

    private SecuredMvc() {
    }

    public static MockMvc of(Object controller, JwtProvider jwt, AuthCookieService cookies) {
        var context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.addBeanFactoryPostProcessor(factory -> {
            factory.registerSingleton("jwtProvider", jwt);
            factory.registerSingleton("authCookieService", cookies);
            factory.registerSingleton("objectMapper", new ObjectMapper());
            factory.registerSingleton("userDetailsService", new ProvitUserDetailsService((UserDAO) null));
            factory.registerSingleton("handlerExceptionResolver",
                    (HandlerExceptionResolver) (request, response, handler, exception) -> null);
        });
        context.register(SecurityConfig.class, SecurityErrorHandler.class);
        context.refresh();
        return MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }
}
