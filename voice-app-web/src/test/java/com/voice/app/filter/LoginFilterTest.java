package com.voice.app.filter;

import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
            assertTrue(LoginFilter.open(path, "POST"));
            assertTrue(LoginFilter.optionalLogin(path));
            assertFalse(LoginFilter.open(path, "GET"));
        }
        assertFalse(LoginFilter.open("/media/images/upload", "POST"));
        assertFalse(LoginFilter.optionalLogin("/media/images/upload"));
        assertFalse(LoginFilter.open("/feedback/submit", "POST"));
        assertFalse(LoginFilter.optionalLogin("/feedback/submit"));
        assertFalse(LoginFilter.open("/feedback/list", "POST"));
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
        for (String path : List.of("join", "join/confirm", "leave", "members", "admins", "dissolve", "admin/add", "admin/remove")) {
            assertFalse(LoginFilter.open("/room/" + path, "POST"));
        }
        assertFalse(LoginFilter.open("/room/current", "GET"));
    }

    @Test
    void loginRefreshAndDocsStayOpen() {
        assertTrue(LoginFilter.open("/auth/login"));
        assertTrue(LoginFilter.open("/auth/login", "POST"));
        assertTrue(LoginFilter.open("/auth/refresh"));
        assertTrue(LoginFilter.open("/health"));
        assertTrue(LoginFilter.open("/banners"));
        assertTrue(LoginFilter.open("/moments/square"));
        assertTrue(LoginFilter.open("/moments/12/comments"));
        assertTrue(LoginFilter.open("/moments/12/comments", "GET"));
        assertFalse(LoginFilter.open("/moments/12/comments", "POST"));
        assertFalse(LoginFilter.open("/moments/12/comments/create", "POST"));
        assertTrue(LoginFilter.open("/user/account/37261948"));
        assertTrue(LoginFilter.open("/user/account/37261948", "GET"));
        assertFalse(LoginFilter.open("/user/account/37261948", "POST"));
        assertTrue(LoginFilter.open("/doc.html"));
        assertFalse(LoginFilter.open("/auth/account"));
        // 全站在线名单必须认证，不能继承别人主页的可选登录规则。
        assertFalse(LoginFilter.open("/user/online", "POST"));
        assertFalse(LoginFilter.optionalLogin("/user/online"));
        assertFalse(LoginFilter.open("/user/follow", "POST"));
        assertFalse(LoginFilter.open("/user/unfollow", "POST"));
        assertFalse(LoginFilter.open("/user/remove-follower", "POST"));
        assertFalse(LoginFilter.open("/user/following"));
        assertFalse(LoginFilter.open("/user/follower"));
        assertFalse(LoginFilter.open("/user/friend"));
        assertFalse(LoginFilter.open("/user/relation"));
        assertFalse(LoginFilter.open("/red-dot/list"));
        assertFalse(LoginFilter.open("/red-dot/read", "POST"));
        assertFalse(LoginFilter.open("/im/credential"));
        assertFalse(LoginFilter.open("/im/credential", "GET"));
        assertFalse(LoginFilter.open("/im/profiles"));
        assertFalse(LoginFilter.open("/im/profiles", "GET"));
        assertFalse(LoginFilter.open("/room/create", "POST"));
        assertFalse(LoginFilter.open("/room/list"));
        // 房外可查看卡片，仍必须携带登录凭证。
        assertFalse(LoginFilter.open("/room/list", "POST"));
        assertFalse(LoginFilter.open("/room/online", "POST"));
        assertFalse(LoginFilter.optionalLogin("/room/online"));
        assertFalse(LoginFilter.open("/room/following", "POST"));
        assertFalse(LoginFilter.optionalLogin("/im/credential"));
        assertFalse(LoginFilter.optionalLogin("/im/profiles"));
        assertFalse(LoginFilter.open("/moments/following"));
        assertFalse(LoginFilter.open("/moments/friends", "POST"));
        assertFalse(LoginFilter.optionalLogin("/moments/friends"));
        assertFalse(LoginFilter.open("/moments/1"));
        assertFalse(LoginFilter.open("/moments/comments/1/delete"));
        assertTrue(LoginFilter.optionalLogin("/moments/square"));
        assertTrue(LoginFilter.optionalLogin("/moments/12/comments"));
        assertFalse(LoginFilter.optionalLogin("/moments/12/comments/create"));
        assertTrue(LoginFilter.optionalLogin("/user/account/37261948"));
        assertFalse(LoginFilter.optionalLogin("/banners"));
        assertFalse(LoginFilter.userAccount("/user/account"));
        assertFalse(LoginFilter.userAccount("/user/account/37261948/extra"));
        assertFalse(LoginFilter.momentComments("/moments/comments"));
        assertFalse(LoginFilter.momentComments("/moments/1/comments/extra"));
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

    @Test
    void heartbeatPathsDoNotRenew() {
        assertTrue(LoginFilter.renews("/auth/account", List.of()));
        assertFalse(LoginFilter.renews("/auth/refresh", List.of()));
        assertFalse(LoginFilter.renews("/room/heartbeat", List.of("/room/heartbeat")));
        assertFalse(LoginFilter.renews("/poll/status", List.of("/poll/*")));
    }
}
