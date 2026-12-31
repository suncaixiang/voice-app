package com.voice.app.module.moment.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.module.moment.facade.MomentFacade;
import com.voice.common.api.PageResult;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.model.MomentQuery;
import com.voice.user.service.MomentService;
import com.voice.user.service.UserPresenceService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证关注与好友动态的登录身份和独立分页参数。
 *
 * @author scx
 */
class MomentControllerTest {
    /** 关注沿用 GET，好友通过请求体翻页，查看人始终取自登录上下文。 */
    @Test
    void bindsViewerAndSeparateCursors() throws Exception {
        var service = mock(MomentService.class);
        when(service.following(any())).thenReturn(new PageResult<>(List.of(), null));
        when(service.friends(any())).thenReturn(new PageResult<>(List.of(), "next"));
        var facade = new MomentFacade();
        ReflectionTestUtils.setField(facade, "moments", service);
        ReflectionTestUtils.setField(facade, "blacklist", mock(com.voice.user.service.UserBlacklistService.class));
        ReflectionTestUtils.setField(facade, "presence", mock(UserPresenceService.class));
        ReflectionTestUtils.setField(facade, "avatars", mock(com.voice.app.module.user.facade.AvatarUrls.class));
        var controller = new MomentController();
        ReflectionTestUtils.setField(controller, "moments", facade);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var viewer = new UserAccountDO();
        viewer.setUserId("01234567");
        viewer.setStatus("INCOMPLETE");
        LoginContext.set(viewer);
        try {
            mvc.perform(get("/moments/following").param("size", "10").param("viewerUserId", "99999999").param("viewerStatus", "NORMAL"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
            mvc.perform(post("/moments/friends").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"cursor\":\"friends-page\",\"size\":15}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.nextCursor").value("next"));
            var query = ArgumentCaptor.forClass(MomentQuery.class);
            verify(service).following(query.capture());
            assertEquals("01234567", query.getValue().getViewerUserId());
            assertEquals("INCOMPLETE", query.getValue().getViewerStatus());
            assertNull(query.getValue().getCursor());
            assertEquals(10, query.getValue().getSize());
            verify(service).friends(query.capture());
            assertEquals("01234567", query.getValue().getViewerUserId());
            assertEquals("INCOMPLETE", query.getValue().getViewerStatus());
            assertEquals("friends-page", query.getValue().getCursor());
            assertEquals(15, query.getValue().getSize());
        } finally {
            LoginContext.clear();
        }
    }
}
