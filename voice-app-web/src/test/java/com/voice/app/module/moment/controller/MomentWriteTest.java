package com.voice.app.module.moment.controller;

import com.voice.app.module.moment.facade.MomentFacade;
import com.voice.app.module.moment.model.request.CreateMomentCommentDTO;
import com.voice.app.module.moment.model.request.PublishMomentDTO;
import com.voice.common.api.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * 验证动态和评论写入接口的响应。
 *
 * @author scx
 */
class MomentWriteTest {
    /** 写入成功后直接返回，不追加展示查询。 */
    @Test
    void publishAndCommentReturnEmptySuccess() {
        var facade = mock(MomentFacade.class);
        var controller = new MomentController();
        ReflectionTestUtils.setField(controller, "moments", facade);
        var post = new PublishMomentDTO();
        post.setContent("hello");
        var comment = new CreateMomentCommentDTO();
        comment.setContent("hi");
        ApiResponse<Void> published = controller.publish(post);
        ApiResponse<Void> commented = controller.addComment(7L, comment);
        assertEquals(0, published.code());
        assertNull(published.data());
        assertEquals(0, commented.code());
        assertNull(commented.data());
        verify(facade).publish(post);
        verify(facade).addComment(7L, comment);
        verifyNoMoreInteractions(facade);
    }
}
