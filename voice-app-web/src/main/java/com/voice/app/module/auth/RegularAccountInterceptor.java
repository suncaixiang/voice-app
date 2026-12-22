package com.voice.app.module.auth;

import com.voice.app.context.LoginContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 复用登录过滤器已核验的身份，限制正式账号专属操作。
 *
 * @author scx
 */
public class RegularAccountInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 仅检查明确声明限制的接口，保留匿名浏览和普通登录查询。
        if (handler instanceof HandlerMethod method && (method.hasMethodAnnotation(RequireRegularAccount.class)
                || AnnotatedElementUtils.hasAnnotation(method.getBeanType(), RequireRegularAccount.class))) {
            LoginContext.requireRegular();
        }
        return true;
    }
}
