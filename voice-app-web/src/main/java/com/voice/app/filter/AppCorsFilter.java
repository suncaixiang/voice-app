package com.voice.app.filter;

import com.voice.app.config.WebProperties;
import com.voice.app.context.ClientHeaders;
import com.voice.infrastructure.web.RequestIds;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 测试环境放行指定浏览器来源。预检不带设备头，必须在设备头过滤器之前结束。
 *
 * @author scx
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AppCorsFilter extends OncePerRequestFilter {
    /** 允许浏览器发送和 App 一致的客户端信息。 */
    static final String ALLOW_HEADERS = String.join(",", "Content-Type", "Authorization", ClientHeaders.LANGUAGE,
            ClientHeaders.DEVICE_ID, ClientHeaders.APP_VERSION, ClientHeaders.PLATFORM,
            ClientHeaders.DEVICE_MODEL, ClientHeaders.OS_VERSION, "X-Request-Id", "X-Room-Session-Id");
    static final String ALLOW_METHODS = "GET,HEAD,POST,PUT,PATCH,DELETE,OPTIONS";

    private final List<String> origins;

    public AppCorsFilter(WebProperties web) {
        List<String> configured = web.getCorsOrigins();
        // 没配来源时不放行任何浏览器，避免空配置变成全开。
        this.origins = configured == null ? List.of() : List.copyOf(configured);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        // 非浏览器或来源不在白名单时不写跨域头，请求照常往下走。
        if (origin == null || !origins.contains(origin)) {
            filterChain.doFilter(request, response);
            return;
        }
        response.setHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
        response.setHeader(HttpHeaders.VARY, HttpHeaders.ORIGIN);
        response.setHeader(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, RequestIds.HEADER);
        // 预检不带设备头，在这里结束，避免被后面的过滤器拒绝。
        if (!CorsUtils.isPreFlightRequest(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        response.setHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, ALLOW_METHODS);
        response.setHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, ALLOW_HEADERS);
        response.setHeader(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600");
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
