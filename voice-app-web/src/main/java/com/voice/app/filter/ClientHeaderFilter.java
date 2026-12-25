package com.voice.app.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.voice.app.context.ClientContext;
import com.voice.app.context.ClientHeaders;
import com.voice.common.api.ApiResponse;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.web.RequestIds;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 业务请求必须带设备号、App 版本、平台和语言，机型及系统版本可选。健康检查和文档不要求。
 *
 * @author scx
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 15)
public class ClientHeaderFilter extends OncePerRequestFilter {
    @Resource
    private ObjectMapper json;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // 健康检查和文档不带设备头，不能按业务请求拒绝。
        if (skip(path(request))) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            ClientContext.set(ClientHeaders.read(request));
            try {
                filterChain.doFilter(request, response);
            } finally {
                // 线程会复用，请求结束必须清掉，避免串到下一个请求。
                ClientContext.clear();
            }
        } catch (BizException ex) {
            // 缺头在过滤器里直接返回，不进控制器。
            write(response, ex.errorCode(), ex.getMessage());
        }
    }

    private void write(HttpServletResponse response, ErrorCode code, String message) throws IOException {
        response.setStatus(code.httpStatus().value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getWriter(), ApiResponse.fail(code.code(), message, RequestIds.current()));
    }

    static boolean skip(String path) {
        // 健康检查、图标和文档没有设备头，不能按业务请求拦截。
        return "/health".equals(path)
                || "/doc.html".equals(path)
                || "/favicon.ico".equals(path)
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/webjars/");
    }

    private static String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        // 上下文路径是部署前缀，业务白名单不含 /app。
        if (context != null && !context.isEmpty() && uri.startsWith(context)) {
            uri = uri.substring(context.length());
        }
        // 去掉末尾斜杠，避免 /health/ 对不上白名单。根路径 / 保留。
        if (uri.length() > 1 && uri.endsWith("/")) {
            uri = uri.substring(0, uri.length() - 1);
        }
        return uri;
    }
}
