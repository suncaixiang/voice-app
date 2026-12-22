package com.voice.app.module.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 在房间会话等业务拦截器之前执行账号资格校验。
 *
 * @author scx
 */
@Configuration(proxyBeanMethods = false)
public class RegularAccountConfiguration implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 由控制器声明限制，避免额外维护路径白名单。
        registry.addInterceptor(new RegularAccountInterceptor()).order(-1);
    }
}
