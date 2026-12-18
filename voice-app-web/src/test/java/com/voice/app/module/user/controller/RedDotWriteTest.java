package com.voice.app.module.user.controller;

import com.voice.app.module.user.facade.RelationFacade;
import com.voice.app.module.user.model.request.RedDotReadDTO;
import com.voice.common.api.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * 验证红点已读写入接口的响应。
 *
 * @author scx
 */
class RedDotWriteTest {
    /** 写入成功后直接返回，不追加展示查询。 */
    @Test
    void readReturnsEmptySuccess() {
        var facade = mock(RelationFacade.class);
        var controller = new RedDotController();
        ReflectionTestUtils.setField(controller, "relations", facade);
        var request = new RedDotReadDTO("FOLLOWER", "3");
        ApiResponse<Void> result = controller.read(request);
        assertEquals(0, result.code());
        assertNull(result.data());
        verify(facade).read(request);
        verifyNoMoreInteractions(facade);
    }
}
