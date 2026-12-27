package com.voice.app.filter;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Set;

/**
 * 按请求路径和 HTTP 方法区分登录要求，独立判断是否续期。
 *
 * @author scx
 */
enum LoginRequestPolicy {
    /** 无需读取凭证。 */
    PUBLIC,
    /** 允许匿名访问，提供凭证时必须认证。 */
    OPTIONAL,
    /** 必须携带有效登录凭证。 */
    REQUIRED;

    /** 登录、刷新和公共配置不读取请求中的凭证。 */
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/health", "/countries", "/banners", "/auth/login", "/auth/refresh", "/doc.html", "/favicon.ico");

    /** 去掉上下文前缀和末尾斜杠，认证和续期使用同一路径。 */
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

    /**
     * 刷新和配置里的心跳、轮询不算有效操作，不滑动 30 天。
     */
    static boolean renews(String path, List<String> skipPaths) {
        // 调整有效期时只认证操作人，避免测试自己的账号时先把会话续满。
        if ("/auth/refresh".equals(path) || "/auth/login".equals(path) || "/test/token/update".equals(path)) {
            return false;
        }
        return skipPaths == null || skipPaths.stream().noneMatch(rule -> matches(path, rule));
    }

    /** 路径规则仅支持整段匹配和末尾星号前缀匹配，空规则跳过。 */
    private static boolean matches(String path, String skip) {
        if (skip == null || skip.isBlank()) {
            return false;
        }
        String rule = skip.strip();
        return rule.endsWith("*") ? path.startsWith(rule.substring(0, rule.length() - 1)) : path.equals(rule);
    }

    /** 根据规范化路径和请求方法一次确定身份要求。 */
    static LoginRequestPolicy classify(String path, String method) {
        if (feedback(path)) {
            return "POST".equalsIgnoreCase(method) ? OPTIONAL : REQUIRED;
        }
        if ("/moments/square".equals(path) || get(method) && (momentComments(path) || userAccount(path))) {
            return OPTIONAL;
        }
        return isPublic(path, method) ? PUBLIC : REQUIRED;
    }

    /** 文档静态资源沿用目录前缀，其余公开接口只允许精确匹配。 */
    private static boolean isPublic(String path, String method) {
        // 登录页设备查询仅公开指定 POST，其他游客或账号接口仍按原策略认证。
        if ("/auth/guest/check".equals(path)) {
            return "POST".equalsIgnoreCase(method);
        }
        return PUBLIC_PATHS.contains(path) || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui") || path.startsWith("/webjars/");
    }

    /** 未登录反馈、类型查询和附件上传仅在 POST 时允许匿名。 */
    private static boolean feedback(String path) {
        return "/feedback/submit-anonymous".equals(path) || "/feedback/issue-types".equals(path)
                || "/media/images/upload-anonymous".equals(path);
    }

    /**
     * 是否为 GET。评论列表只放行查询。
     */
    private static boolean get(String method) {
        // 方法缺失或不是 GET 时不当查询，写操作不能跟着公开。
        return method != null && "GET".equalsIgnoreCase(method);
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
}
