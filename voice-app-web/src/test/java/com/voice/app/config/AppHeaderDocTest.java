package com.voice.app.config;

import com.voice.app.module.auth.controller.AuthController;
import com.voice.app.module.auth.model.request.GuestLoginCheckDTO;
import com.voice.app.module.feedback.controller.FeedbackController;
import com.voice.app.module.feedback.model.request.SubmitFeedbackDTO;
import com.voice.app.module.media.controller.MediaController;
import com.voice.app.module.media.model.request.AnonymousMediaUploadDTO;
import io.swagger.v3.oas.models.Operation;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 核对反馈文档与接口的登录及设备请求头要求。
 *
 * @author scx
 */
class AppHeaderDocTest {
    /** 登录之前可查询设备是否有三方登录记录，需要设备号，不要求已有账号。 */
    @Test
    void guestCheckDoesNotRequireToken() throws NoSuchMethodException {
        var method = new HandlerMethod(new AuthController(), "checkGuestLogin", GuestLoginCheckDTO.class,
                jakarta.servlet.http.HttpServletResponse.class);
        var headers = new AppHeaderDoc().customize(new Operation(), method).getParameters();
        assertTrue(headers.stream().anyMatch(h -> "X-Device-Id".equals(h.getName()) && h.getRequired()));
        assertFalse(headers.stream().anyMatch(h -> "Authorization".equals(h.getName())));
    }

    /** 登录问题上传、提交和类型查询允许选传凭证，普通接口仍须登录。 */
    @Test
    void feedbackHeadersMatchAuthenticationRules() throws NoSuchMethodException {
        var controller = new FeedbackController();
        var media = new MediaController();
        var headers = new AppHeaderDoc().customize(new Operation(), new HandlerMethod(controller, "issueTypes")).getParameters();
        assertFalse(headers.stream().filter(h -> "Authorization".equals(h.getName())).findFirst().orElseThrow().getRequired());
        assertTrue(headers.stream().anyMatch(h -> "X-Device-Id".equals(h.getName()) && h.getRequired()));
        checkHeaders(new HandlerMethod(controller, "submit", SubmitFeedbackDTO.class), true);
        checkHeaders(new HandlerMethod(controller, "submitAnonymous", SubmitFeedbackDTO.class), false);
        checkHeaders(new HandlerMethod(media, "uploadImage", String.class, MultipartFile.class), true);
        checkHeaders(new HandlerMethod(media, "uploadAnonymous", AnonymousMediaUploadDTO.class), false);
    }

    /** 两类入口的设备号必填，机型和系统版本可选，仅普通入口要求必传登录凭证。 */
    private static void checkHeaders(HandlerMethod method, boolean loggedIn) {
        var headers = new AppHeaderDoc().customize(new Operation(), method).getParameters();
        if (loggedIn) {
            assertTrue(headers.stream().anyMatch(h -> "Authorization".equals(h.getName()) && h.getRequired()));
        } else {
            assertFalse(headers.stream().filter(h -> "Authorization".equals(h.getName())).findFirst().orElseThrow().getRequired());
        }
        assertTrue(headers.stream().anyMatch(h -> "X-Device-Id".equals(h.getName()) && h.getRequired()));
        assertTrue(headers.stream().anyMatch(h -> "X-Device-Model".equals(h.getName()) && !h.getRequired()));
        assertTrue(headers.stream().anyMatch(h -> "X-OS-Version".equals(h.getName()) && !h.getRequired()));
    }
}
