package com.provit.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 설정 (기존 servlet-context.xml 대체)
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String uploadBaseDir;

    public WebConfig(@Value("${file.upload.base-dir:D:/fileStorage_Provit}") String uploadBaseDir) {
        this.uploadBaseDir = uploadBaseDir;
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
}
