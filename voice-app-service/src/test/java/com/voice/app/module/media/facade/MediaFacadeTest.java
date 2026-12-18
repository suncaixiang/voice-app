package com.voice.app.module.media.facade;

import com.voice.app.context.LoginContext;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.ImageScene;
import com.voice.infrastructure.media.model.MediaUpload;
import com.voice.infrastructure.media.model.StoredObject;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.service.MediaResourceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 验证统一媒体入口的登录要求、媒体地址和运营场景限制。
 *
 * @author scx
 */
class MediaFacadeTest {
    /** 校验传给资源服务的文件和场景。 */
    private final MediaResourceService resources = mock(MediaResourceService.class);
    /** 使用真实门面校验上传场景。 */
    private final MediaFacade facade = new MediaFacade();
    /** 仅验证场景和资源登记，文件格式由存储层测试覆盖。 */
    private final MockMultipartFile file = new MockMultipartFile("file", new byte[]{1});

    /** 在已登录状态下验证场景限制，避免未登录异常掩盖权限问题。 */
    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(facade, "resources", resources);
        var user = new UserAccountDO();
        user.setUserId("01234567");
        LoginContext.set(user);
    }

    /** 每次请求结束后清理登录人。 */
    @AfterEach
    void clear() {
        LoginContext.clear();
    }

    /** 场景解析会忽略大小写和首尾空白，拒绝运营场景时不能写入存储或资源表。 */
    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", " admin ", "LOGIN_FEEDBACK", "UNKNOWN", ""})
    void rejectsAdminAndInvalidScenes(String scene) {
        var error = assertThrows(BizException.class, () -> facade.uploadImage(scene, file));
        assertEquals(ErrorCode.BAD_REQUEST, error.errorCode());
        verifyNoInteractions(resources);
    }

    /** 需审核的图片和免审的反馈附件共用上传和展示地址映射。 */
    @ParameterizedTest
    @EnumSource(value = ImageScene.class, names = {"AVATAR", "BACKGROUND", "MOMENT", "ROOM_COVER", "FEEDBACK"})
    void recordsAppSceneAndReturnsUrl(ImageScene scene) {
        var request = new MediaUpload(scene, file, file.getSize());
        var stored = new StoredObject();
        stored.setObjectKey(scene.directory() + "/example.png");
        stored.setUrl("https://cdn.example.invalid/" + stored.getObjectKey());
        when(resources.upload(request)).thenReturn(stored);
        var result = facade.uploadImage(scene.name(), file);
        verify(resources).upload(request);
        assertEquals(stored.getObjectKey(), result.objectKey());
        assertEquals(stored.getUrl(), result.url());
    }
}
