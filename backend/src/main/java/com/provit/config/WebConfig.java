package com.provit.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.provit.common.resolver.LoginUserArgumentResolver;

/**
 * Spring MVC 설정 (기존 servlet-context.xml 대체)
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final LoginUserArgumentResolver loginUserArgumentResolver;
    private final String uploadBaseDir;

    public WebConfig(LoginUserArgumentResolver loginUserArgumentResolver,
            @Value("${file.upload.base-dir:D:/fileStorage_Provit}") String uploadBaseDir) {
        this.loginUserArgumentResolver = loginUserArgumentResolver;
        this.uploadBaseDir = uploadBaseDir;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(loginUserArgumentResolver);
    }

    /**
     * 게시글/프로필 이미지만 공개한다. 포트폴리오 폴더는 등록하지 않는다.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/post_uploadfile/**")
                .addResourceLocations("file:" + uploadBaseDir + "/post_uploadfile/");
        registry.addResourceHandler("/uploads/profile_uploadfile/**")
                .addResourceLocations("file:" + uploadBaseDir + "/profile_uploadfile/");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*", "http://192.168.*:*",
                        "https://*.ngrok-free.app", "https://*.ngrok-free.dev", "https://*.ngrok.io",
                        "https://*.trycloudflare.com")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
