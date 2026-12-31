package com.provit.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

/**
 * Spring Security에 등록된 로그인 회원의 userNum을 컨트롤러 파라미터로 주입한다.
 * 로그인 없이 호출할 수 있는 API에서는 비로그인일 때 null이 들어온다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@AuthenticationPrincipal(expression = "#this == 'anonymousUser' ? null : userNum")
public @interface LoginUser {
}
