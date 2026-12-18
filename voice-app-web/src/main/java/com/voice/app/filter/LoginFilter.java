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
import java.util.List;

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
        if (open(path(request), request.getMethod()) && !optionalBearer(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            authenticate(request);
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

    private void authenticate(HttpServletRequest request) {
        String token = accessToken(request.getHeader("Authorization"));
        LoginSessions.AuthenticatedSession session = loginSessions.authenticateSession(token,
                renews(path(request), properties.getSecurity().getToken().getRenewalSkipPaths()));
        UserAccountDO account = accounts.getByUserId(session.userId());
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
        LoginContext.set(account, session.sessionId());
    }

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

    /**
     * 刷新和配置里的心跳、轮询不算有效操作，不滑动 30 天。
     */
    static boolean renews(String path, List<String> skipPaths) {
        // 登录和刷新不是一次有效操作，不把 30 天会话再顺延。
        if ("/auth/refresh".equals(path) || "/auth/login".equals(path)) {
            return false;
        }
        // 没配跳过名单时，其余请求都算有效操作。
        if (skipPaths == null) {
            return true;
        }
        for (String skip : skipPaths) {
            // 空规则不能匹配所有路径，跳过。
            if (skip == null || skip.isBlank()) {
                continue;
            }
            String rule = skip.strip();
            // 星号是前缀，用来放过心跳和轮询。精确路径整段相等才跳过。
            if (rule.endsWith("*")) {
                if (path.startsWith(rule.substring(0, rule.length() - 1))) {
                    return false;
                }
            } else if (path.equals(rule)) {
                return false;
            }
        }
        return true;
    }

    static String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        // 上下文路径是部署前缀，公开白名单不含 /app。
        if (context != null && !context.isEmpty() && uri.startsWith(context)) {
            uri = uri.substring(context.length());
        }
        // 去掉末尾斜杠，避免 /health/ 对不上白名单。根路径 / 保留。
        if (uri.length() > 1 && uri.endsWith("/")) {
            uri = uri.substring(0, uri.length() - 1);
        }
        return uri;
    }

    static boolean open(String path) {
        return open(path, "GET");
    }

    /**
     * 公开接口。同一 URL 既有查询也有写操作时，必须连方法一起判断。
     */
    static boolean open(String path, String method) {
        // 反馈只放行类型查询和两个免登录入口，普通上传、提交仍需登录。
        if (feedback(path)) {
            return "POST".equalsIgnoreCase(method);
        }
        // GET /moments/{id}/comments 是看评论，可不登录。发表走 /comments/create，必须登录。
        // GET /user/account/{userId} 是看别人资料，可不登录。
        if ("/moments/square".equals(path) || (momentComments(path) && get(method)) || (userAccount(path) && get(method))) {
            return true;
        }
        // 配置、登录、刷新和文档本身没有登录态，始终公开。
        return "/health".equals(path)
                || "/countries".equals(path)
                || "/banners".equals(path)
                || "/auth/login".equals(path)
                || "/auth/refresh".equals(path)
                || "/doc.html".equals(path)
                || "/favicon.ico".equals(path)
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/webjars/");
    }

    /**
     * 反馈等公开接口带凭证时仍须核验，不能将无效凭证降级为匿名请求。
     */
    static boolean optionalLogin(String path) {
        return "/moments/square".equals(path) || momentComments(path) || userAccount(path) || feedback(path);
    }

    /** 反馈公开入口允许省略凭证，携带凭证时认证并保留当前账号。 */
    private static boolean feedback(String path) {
        return "/feedback/submit-anonymous".equals(path) || "/feedback/issue-types".equals(path)
                || "/media/images/upload-anonymous".equals(path);
    }

    /**
     * 别人主页头。路径是 /user/account/{userId}。
     */
    static boolean userAccount(String path) {
        // 路径缺失不能当成别人主页，否则未知请求会公开。
        if (path == null) {
            return false;
        }
        String prefix = "/user/account/";
        if (!path.startsWith(prefix)) {
            return false;
        }
        String rest = path.substring(prefix.length());
        // 没有用户号，或用户号后面还有路径，都不是主页头。
        return !rest.isEmpty() && rest.indexOf('/') < 0;
    }

    /**
     * 是否为 GET。评论列表只放行查询。
     */
    private static boolean get(String method) {
        // 方法缺失或不是 GET 时不当查询，写操作不能跟着公开。
        return method != null && "GET".equalsIgnoreCase(method);
    }

    /**
     * 是否为评论列表路径 {@code /moments/{id}/comments}。发表走 {@code /comments/create}。
     */
    static boolean momentComments(String path) {
        // 路径缺失不能当成评论列表。
        if (path == null) {
            return false;
        }
        String prefix = "/moments/";
        String suffix = "/comments";
        // 发表走 /comments/create。只有「动态 id + /comments」才是可匿名的列表。
        if (!path.startsWith(prefix) || !path.endsWith(suffix)) {
            return false;
        }
        int start = prefix.length();
        int end = path.length() - suffix.length();
        // /moments/comments 也会同时匹配前后缀，中间没有动态 id，不能当评论列表。
        if (end <= start) {
            return false;
        }
        String middle = path.substring(start, end);
        // 中间再有斜杠就含别的动作，不能跟着列表公开。
        return middle.indexOf('/') < 0;
    }

    /**
     * 公开接口带了 Authorization 时按登录处理。没带则保持匿名。
     */
    private boolean optionalBearer(HttpServletRequest request) {
        // 只在允许两种身份的接口读取可选凭证。
        if (!optionalLogin(path(request))) {
            return false;
        }
        String header = request.getHeader("Authorization");
        // 空白头当没带，保持匿名，避免把空凭证判成无效。
        return header != null && !header.isBlank();
    }
}
