package com.voice.app.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.voice.app.context.LoginContext;
import com.voice.common.api.ApiResponse;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.common.security.BearerTokens;
import com.voice.infrastructure.config.VoiceProperties;
import com.voice.infrastructure.web.RequestIds;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountStatus;
import com.voice.user.manager.LoginSessions;
import com.voice.user.service.AccountService;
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
 * 公开接口放行。其他接口只认 Authorization 里的 Access Token，不读 URL 参数。
 *
 * @author scx
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LoginFilter extends OncePerRequestFilter {
    @Resource
    private LoginSessions loginSessions;
    @Resource
    private AccountService accounts;
    @Resource
    private VoiceProperties properties;
    @Resource
    private ObjectMapper json;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // 公开接口没带凭证直接放行。带了凭证仍要校验，广场用它填 liked 和能否关注。
        String path = LoginRequestPolicy.path(request);
        LoginRequestPolicy policy = LoginRequestPolicy.classify(path, request.getMethod());
        String header = request.getHeader("Authorization");
        if (policy == LoginRequestPolicy.PUBLIC
                || policy == LoginRequestPolicy.OPTIONAL && (header == null || header.isBlank())) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            authenticate(header, path);
            try {
                filterChain.doFilter(request, response);
            } finally {
                // 线程会复用，请求结束清掉，避免串到下一个请求。
                LoginContext.clear();
            }
        } catch (BizException ex) {
            // 凭证问题在过滤器里返回，不进控制器。
            write(response, ex.errorCode(), ex.getMessage());
        }
    }

    /** 认证后重新核对账号状态，仅为有效请求绑定登录上下文。 */
    private void authenticate(String header, String path) {
        String token = accessToken(header);
        LoginSessions.AuthenticatedSession session = loginSessions.authenticateSession(token,
                LoginRequestPolicy.renews(path, properties.getSecurity().getToken().getRenewalSkipPaths()));
        var account = accounts.loginAccount(session.userId());
        // 注销号仍占用户号，凭证立即作废，不当已登录。
        if (account == null || AccountStatus.CANCELLED.matches(account.getStatus())) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        // 封禁单独返回，客户端要能区分未登录和被封。
        if (AccountStatus.BANNED.matches(account.getStatus())) {
            // 仅清理本次认证对应的房间，避免误退新登录。
            loginSessions.notifyInvalidated(session.userId(), session.sessionId());
            throw new BizException(ErrorCode.BANNED);
        }
        // 兼容现有登录上下文和 IM 的账号参数，快照仅用于本次请求。
        LoginContext.set(account.clone(UserAccountDO.class), session.sessionId());
    }

    /** 在进入控制器前按统一业务错误格式返回认证失败信息。 */
    private void write(HttpServletResponse response, ErrorCode code, String message) throws IOException {
        response.setStatus(code.httpStatus().value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        // 凭证失败不能被缓存，否则换号后仍可能看到旧的未登录。
        response.setHeader("Cache-Control", "no-store");
        json.writeValue(response.getWriter(), ApiResponse.fail(code.code(), message, RequestIds.current()));
    }

    /**
     * 没有 Authorization 是未携带凭证。格式不对按访问凭证无效处理。
     */
    static String accessToken(String header) {
        String token = BearerTokens.parse(header);
        // 两端沿用相同错误码，登录态及续期仍由各自的过滤器管理。
        if (token == null) {
            throw new BizException(ErrorCode.TOKEN_MISSING);
        }
        if (token.isEmpty()) {
            throw new BizException(ErrorCode.ACCESS_TOKEN_INVALID_OR_EXPIRED);
        }
        return token;
    }
}
