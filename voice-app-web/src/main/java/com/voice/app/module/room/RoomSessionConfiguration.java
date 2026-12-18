package com.voice.app.module.room;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 按注解启用会话校验，后续业务无需维护路径清单。
 *
 * @author scx
 */
@Configuration
public class RoomSessionConfiguration implements WebMvcConfigurer {
    /** 房间内操作的登录会话和角色校验。 */
    @Resource
    private RoomSessionInterceptor interceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 统一注册到 MVC，由拦截器按注解筛选，新增房间接口无需维护路径列表。
        registry.addInterceptor(interceptor);
    }
}
