package com.voice.app.module.auth.controller;

import com.voice.app.module.auth.facade.AuthFacade;
import com.voice.app.module.user.model.request.CompleteProfileDTO;
import com.voice.common.api.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * 验证完善和修改资料的成功响应。
 *
 * @author scx
 */
class AuthControllerTest {
    /** 保存成功只返回统一成功标识，不再读取或返回账号资料。 */
    @Test
    void updateReturnsEmptySuccess() {
        var auth = mock(AuthFacade.class);
        var controller = new AuthController();
        ReflectionTestUtils.setField(controller, "auth", auth);
        var request = new CompleteProfileDTO("Nora", null, null, null, "FEMALE", "2000-01-15", "SA");
        ApiResponse<Void> result = controller.update(request);
        assertEquals(0, result.code());
        assertNull(result.data());
        verify(auth).update(request);
        ApiResponse<Void> completed = controller.complete(request);
        assertEquals(0, completed.code());
        assertNull(completed.data());
        verify(auth).complete(request);
        verifyNoMoreInteractions(auth);
    }
}
