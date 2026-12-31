package com.voice.app.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.voice.app.context.LoginContext;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.user.manager.LoginSessions;
import com.voice.user.model.LoginAccount;
import com.voice.user.service.AccountService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 公开路径白名单。关注、红点和关注动态都要登录。
 *
 * @author scx
 */
class LoginFilterTest {
    /** 反馈类型和未登录入口允许不带凭证，原提交及上传路径必须登录。 */
    @Test
    void feedbackSupportsOptionalLogin() {
        for (String path : List.of("/feedback/issue-types", "/feedback/submit-anonymous", "/media/images/upload-anonymous")) {
            assertEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify(path, "POST"));
            assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify(path, "GET"));
        }
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/media/images/upload", "POST"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/media/images/upload", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/feedback/submit", "POST"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/feedback/submit", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/feedback/list", "POST"));
    }

    /** 即使路径允许匿名，也不能将带错误凭证的请求降级成登录问题反馈。 */
    @Test
    void feedbackRejectsMalformedAuthorization() throws Exception {
        var filter = new LoginFilter();
        ReflectionTestUtils.setField(filter, "json", new ObjectMapper());
        for (String path : List.of("/feedback/submit", "/feedback/submit-anonymous", "/feedback/issue-types",
                "/media/images/upload", "/media/images/upload-anonymous")) {
            var request = new MockHttpServletRequest("POST", "/app" + path);
            request.setContextPath("/app");
            request.setQueryString("scene=LOGIN_FEEDBACK");
            request.addHeader("Authorization", "Token invalid");
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> {
                throw new AssertionError("无效凭证不能进入业务层");
            });
            assertEquals(401, response.getStatus());
            assertTrue(response.getContentAsString().contains("40103"));
        }
    }

    /** 未携带凭证时，普通提交在过滤器返回缺少令牌，匿名提交可以进入控制器。 */
    @Test
    void onlyAnonymousSubmissionCanOmitToken() throws Exception {
        var filter = new LoginFilter();
        ReflectionTestUtils.setField(filter, "json", new ObjectMapper());
        for (String path : List.of("/feedback/submit", "/feedback/submit-anonymous")) {
            var request = new MockHttpServletRequest("POST", "/app" + path);
            request.setContextPath("/app");
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> response.setStatus(204));
            if (path.equals("/feedback/submit")) {
                assertEquals(401, response.getStatus());
                assertTrue(response.getContentAsString().contains("40102"));
            } else {
                assertEquals(204, response.getStatus());
            }
        }
    }

    /** 通用上传不会因为传了未登录的场景值而获得匿名权限。 */
    @Test
    void mediaUploadRemainsProtectedRegardlessOfScene() throws Exception {
        var filter = new LoginFilter();
        ReflectionTestUtils.setField(filter, "json", new ObjectMapper());
        for (String path : List.of("/media/images/upload", "/media/images/upload-anonymous")) {
            var request = new MockHttpServletRequest("POST", path);
            request.setQueryString("scene=LOGIN_FEEDBACK");
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> response.setStatus(204));
            assertEquals(path.endsWith("upload-anonymous") ? 204 : 401, response.getStatus());
        }
    }

    @Test
    void roomMembershipAlwaysRequiresLogin() {
        for (String path : List.of("track", "join", "join/confirm", "leave", "members", "admins", "dissolve",
                "admin/add", "admin/remove")) {
            assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/" + path, "POST"));
        }
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/current", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/mine", "POST"));
    }

    /** 全量敏感词接口仅对已登录客户端开放。 */
    @Test
    void wordListRequiresLogin() {
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/sensitive-words/list", "POST"));
    }

    /** 账号管理仅限已认证请求，不能继承登录和刷新的匿名规则。 */
    @Test
    void identityManagementRequiresLogin() {
        for (String action : List.of("list", "bind", "unbind")) {
            assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/auth/identity/" + action, "POST"));
        }
    }

    @Test
    void loginRefreshAndDocsStayOpen() {
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/auth/login", "GET"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/auth/login", "POST"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/auth/refresh", "GET"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/health", "GET"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/banners", "GET"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/square", "GET"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/12/comments", "GET"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/12/comments", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/12/comments", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/12/comments/create", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/account/37261948", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/account/37261948", "POST"));
        assertNotEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/doc.html", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/auth/account", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/auth/upgrade", "POST"));
        // 主页、全站在线名单和个人黑名单都需要明确的查看人，游客登录也可用。
        for (String action : List.of("add", "remove", "list")) {
            assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/blacklist/" + action, "POST"));
        }
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/online", "POST"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/user/online", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/follow", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/unfollow", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/remove-follower", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/following", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/follower", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/friend", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/relation", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/red-dot/list", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/red-dot/read", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/im/credential", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/im/credential", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/im/profiles", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/im/profiles", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/create", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/list", "GET"));
        // 房外可查看卡片，仍必须携带登录凭证。
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/list", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/online", "POST"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/room/online", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/room/following", "POST"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/im/credential", "GET"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/im/profiles", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/following", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/friends", "POST"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/likes", "POST"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/moments/friends", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/1", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/moments/comments/1/delete", "GET"));
        assertEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/moments/square", "GET"));
        assertEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/moments/12/comments", "GET"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/moments/12/comments/create", "GET"));
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify("/user/account/37261948", "GET"));
        assertNotEquals(LoginRequestPolicy.OPTIONAL, LoginRequestPolicy.classify("/banners", "GET"));
        assertFalse(LoginRequestPolicy.momentComments("/moments/comments"));
        assertFalse(LoginRequestPolicy.momentComments("/moments/1/comments/extra"));
    }

    @Test
    void missingHeaderIsNotAnExpiredToken() {
        BizException ex = assertThrows(BizException.class, () -> LoginFilter.accessToken(null));
        assertEquals(ErrorCode.TOKEN_MISSING, ex.errorCode());
        ex = assertThrows(BizException.class, () -> LoginFilter.accessToken("   "));
        assertEquals(ErrorCode.TOKEN_MISSING, ex.errorCode());
    }

    @Test
    void malformedBearerIsRejected() {
        BizException ex = assertThrows(BizException.class, () -> LoginFilter.accessToken("Token abc"));
        assertEquals(ErrorCode.ACCESS_TOKEN_INVALID_OR_EXPIRED, ex.errorCode());
    }

    /** 测试接口必须认证，不能在调整有效期前先续期操作人自己的会话。 */
    @Test
    void tokenTestRequiresLoginWithoutRenewal() {
        var request = new MockHttpServletRequest("POST", "/app/test/token/update");
        request.setContextPath("/app");
        String path = LoginRequestPolicy.path(request);
        assertEquals(LoginRequestPolicy.REQUIRED, LoginRequestPolicy.classify(path, "POST"));
        assertFalse(LoginRequestPolicy.renews(path, List.of()));
    }

    @Test
    void heartbeatPathsDoNotRenew() {
        assertTrue(LoginRequestPolicy.renews("/auth/account", List.of()));
        assertFalse(LoginRequestPolicy.renews("/auth/refresh", List.of()));
        assertFalse(LoginRequestPolicy.renews("/room/heartbeat", List.of("/room/heartbeat")));
        assertFalse(LoginRequestPolicy.renews("/poll/status", List.of("/poll/*")));
    }

    /** 登录过滤器只查本次认证投影，保留本人和 IM 使用的字段并在请求后清空。 */
    @Test
    void bindsProjectedAccountToCurrentRequest() throws Exception {
        var filter = new LoginFilter();
        var sessions = Mockito.mock(LoginSessions.class);
        var accounts = Mockito.mock(AccountService.class);
        var account = new LoginAccount();
        account.setId(12L);
        account.setUserId("00001111");
        account.setStatus("NORMAL");
        account.setAccountType("REGULAR");
        account.setAvatarKey("published");
        account.setCountryCode("AE");
        Mockito.when(sessions.authenticateSession(Mockito.anyString(), Mockito.anyBoolean()))
                .thenReturn(new LoginSessions.AuthenticatedSession(account.getUserId(), "login"));
        Mockito.when(accounts.loginAccount(account.getUserId())).thenReturn(account);
        ReflectionTestUtils.setField(filter, "loginSessions", sessions);
        ReflectionTestUtils.setField(filter, "accounts", accounts);
        ReflectionTestUtils.setField(filter, "properties", new com.voice.infrastructure.config.VoiceProperties());
        var request = new MockHttpServletRequest("GET", "/auth/account");
        ReflectionTestUtils.setField(filter, "json", new ObjectMapper());
        String token = com.voice.common.security.TokenCodec.newToken(new java.security.SecureRandom());
        request.addHeader("Authorization", "Bearer " + token);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (input, output) -> {
            response.setStatus(204);
            var current = LoginContext.require();
            assertEquals(12L, current.getId());
            assertEquals("published", current.getAvatarKey());
            assertEquals("AE", current.getCountryCode());
            assertEquals("login", LoginContext.requireSessionId());
            org.junit.jupiter.api.Assertions.assertNull(current.getRegisterIp());
        });
        assertEquals(204, response.getStatus());
        Mockito.verify(accounts).loginAccount("00001111");
        Mockito.verifyNoMoreInteractions(accounts);
        org.junit.jupiter.api.Assertions.assertNull(LoginContext.current());
        // 同一线程接着处理可匿名的反馈，不能沿用上一位用户的登录身份。
        var anonymous = new MockHttpServletRequest("POST", "/feedback/submit-anonymous");
        var next = new MockHttpServletResponse();
        filter.doFilter(anonymous, next, (input, output) -> {
            org.junit.jupiter.api.Assertions.assertNull(LoginContext.current());
            next.setStatus(204);
        });
        assertEquals(204, next.getStatus());
        Mockito.verifyNoMoreInteractions(accounts);
    }

    /** 同一路径切换读写方法时，不沿用上一次请求的登录要求。 */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "POST,/feedback/submit-anonymous,OPTIONAL",
            "GET,/feedback/submit-anonymous,REQUIRED",
            "GET,/moments/12/comments,OPTIONAL",
            "POST,/moments/12/comments,REQUIRED",
            "POST,/auth/refresh,PUBLIC",
            "POST,/auth/guest/check,PUBLIC",
            "GET,/auth/guest/check,REQUIRED",
            "POST,/auth/guest/check/more,REQUIRED",
            "POST,/media/images/upload,REQUIRED"
    })
    void classifyWithContext(String method, String path, LoginRequestPolicy expected) {
        var request = new org.springframework.mock.web.MockHttpServletRequest(method, "/app" + path + "/");
        request.setContextPath("/app");
        assertEquals(expected, LoginRequestPolicy.classify(LoginRequestPolicy.path(request), method));
    }
}
