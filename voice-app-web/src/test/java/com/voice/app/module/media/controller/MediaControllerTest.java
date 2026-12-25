package com.voice.app.module.media.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.filter.ClientHeaderFilter;
import com.voice.app.module.media.facade.MediaFacade;
import com.voice.infrastructure.media.ImageScene;
import com.voice.infrastructure.media.model.MediaUpload;
import com.voice.infrastructure.media.model.StoredObject;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountType;
import com.voice.user.service.MediaResourceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证反馈复用单文件媒体上传协议，按问题场景区分上传入口。
 *
 * @author scx
 */
class MediaControllerTest {
    /** 验证上传登记的场景。 */
    private final MediaResourceService resources = mock(MediaResourceService.class);
    /** 真实上传控制器和门面。 */
    private MockMvc mvc;

    /** 保留请求参数绑定和异常响应处理。 */
    @BeforeEach
    void setup() {
        var facade = new MediaFacade();
        ReflectionTestUtils.setField(facade, "resources", resources);
        var controller = new MediaController();
        ReflectionTestUtils.setField(controller, "media", facade);
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .addFilters(new ClientHeaderFilter())
                .defaultRequest(multipart("/").header("X-Device-Id", "device-A").header("X-App-Version", "1.0.0")
                        .header("X-Device-Model", "SM-S928B").header("X-OS-Version", "15")
                        .header("X-Platform", "ANDROID").header("Accept-Language", "en"))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    /** 清除测试登录态，避免影响其他用例。 */
    @AfterEach
    void clear() {
        LoginContext.clear();
    }

    /** 已登录游客按普通媒体协议上传，获取对象键和展示地址。 */
    @Test
    void guestUploadsFeedbackThroughMedia() throws Exception {
        var user = new UserAccountDO();
        user.setUserId("01234567");
        user.setAccountType(AccountType.GUEST.name());
        LoginContext.set(user);
        var video = new MockMultipartFile("file", "clip.mov", "video/quicktime", new byte[20]);
        var stored = new StoredObject();
        stored.setObjectKey("feedback/20261217/" + "a".repeat(32) + ".mov");
        stored.setUrl("https://cdn.example.invalid/" + stored.getObjectKey());
        var request = new MediaUpload(ImageScene.FEEDBACK, video, 20L);
        when(resources.upload(request)).thenReturn(stored);
        // 客户端传入的用户号不参与资源登记。
        mvc.perform(multipart("/media/images/upload").file(video)
                        .param("scene", "FEEDBACK").param("userId", "87654321"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.objectKey").value(stored.getObjectKey()))
                .andExpect(jsonPath("$.data.url").value(stored.getUrl()))
                .andExpect(jsonPath("$.data.attachmentNo").doesNotExist());
        verify(resources).upload(request);
    }

    /** 匿名用户被拒绝，登录游客可以提交同一份举报视频。 */
    @Test
    void requiresLoginForReportEvidence() throws Exception {
        var clip = new MockMultipartFile("file", "clip.mp4", "video/mp4", new byte[20]);
        String url = "/media/images/upload?scene=REPORT";
        mvc.perform(multipart(url).file(clip)).andExpect(status().isUnauthorized());
        verifyNoInteractions(resources);
        var user = new UserAccountDO();
        user.setUserId("01234567");
        user.setAccountType(AccountType.GUEST.name());
        LoginContext.set(user);
        var upload = new MediaUpload(ImageScene.REPORT, clip, 20);
        var stored = new StoredObject();
        stored.setObjectKey("report/20261222/" + "b".repeat(32) + ".mp4");
        stored.setUrl("https://cdn.example.invalid/" + stored.getObjectKey());
        when(resources.upload(upload)).thenReturn(stored);
        mvc.perform(multipart(url).file(clip))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.url").value(stored.getUrl()))
                .andExpect(jsonPath("$.data.objectKey").value(stored.getObjectKey()));
    }

    /** 未登录附件通过独立入口上传，只登记登录问题场景。 */
    @Test
    void anonymousFeedbackUsesLoginFeedbackScene() throws Exception {
        var video = new MockMultipartFile("file", "clip.mp4", "video/mp4", new byte[20]);
        var request = new MediaUpload(ImageScene.LOGIN_FEEDBACK, video, 20L);
        var stored = new StoredObject();
        stored.setObjectKey("feedback/login/20261217/" + "c".repeat(32) + ".mp4");
        stored.setUrl("https://cdn.example.invalid/" + stored.getObjectKey());
        when(resources.upload(request)).thenReturn(stored);
        mvc.perform(multipart("/media/images/upload-anonymous?scene=LOGIN_FEEDBACK").file(video)
                        .param("userId", "87654321"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.objectKey").value(stored.getObjectKey()))
                .andExpect(jsonPath("$.data.url").value(stored.getUrl()));
        verify(resources).upload(request);
    }

    /** 已登录用户也能通过免登录入口上传登录问题附件。 */
    @Test
    void loggedInCanUploadLoginFeedback() throws Exception {
        var user = new UserAccountDO();
        user.setUserId("01234567");
        LoginContext.set(user);
        var file = new MockMultipartFile("file", new byte[8]);
        var upload = new MediaUpload(ImageScene.LOGIN_FEEDBACK, file, 8L);
        var stored = new StoredObject();
        stored.setObjectKey("feedback/login/20261218/" + "b".repeat(32) + ".png");
        when(resources.upload(upload)).thenReturn(stored);
        mvc.perform(multipart("/media/images/upload-anonymous").file(file)
                        .param("scene", "LOGIN_FEEDBACK").param("userId", "87654321"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.objectKey").value(stored.getObjectKey()));
        verify(resources).upload(upload);
    }

    /** 免登录入口拒绝其他场景和缺失文件，普通入口拒绝登录问题附件。 */
    @Test
    void rejectsWrongEndpointOrMissingFile() throws Exception {
        String path = "/media/images/upload-anonymous";
        for (ImageScene scene : ImageScene.values()) {
            if (scene != ImageScene.LOGIN_FEEDBACK) {
                mvc.perform(multipart(path).file("file", new byte[8]).param("scene", scene.name()))
                        .andExpect(status().isBadRequest());
            }
        }
        mvc.perform(multipart(path).param("scene", "LOGIN_FEEDBACK")).andExpect(status().isBadRequest());
        var user = new UserAccountDO();
        user.setUserId("01234567");
        LoginContext.set(user);
        mvc.perform(multipart("/media/images/upload").file("file", new byte[8]).param("scene", "LOGIN_FEEDBACK"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(resources);
    }

    /** 无登录用户时，其他场景不能写入文件和资源表。 */
    @Test
    void anonymousCannotUploadAvatar() throws Exception {
        mvc.perform(multipart("/media/images/upload").file("file", new byte[8]).param("scene", "AVATAR"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(resources);
    }
}
