package com.voice.app.module.moment.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.RegularAccountInterceptor;
import com.voice.app.module.moment.facade.MomentFacade;
import com.voice.app.module.user.facade.AvatarUrls;
import com.voice.common.api.PageResult;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountType;
import com.voice.user.model.MomentCommentView;
import com.voice.user.model.MomentLikeView;
import com.voice.user.model.MomentQuery;
import com.voice.user.service.MomentService;
import com.voice.user.service.ProfileImageDisplayService;
import com.voice.user.service.UserBlacklistService;
import com.voice.user.service.UserPresenceService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证动态列表的登录身份、独立分页参数和点赞用户的展示字段。
 *
 * @author scx
 */
class MomentControllerTest {
    /** 登录后读取历史回复也不查询黑名单，响应只保留评论展示字段和翻页游标。 */
    @Test
    void commentsSkipBlacklistLookup() throws Exception {
        var service = mock(MomentService.class);
        var blacklist = mock(UserBlacklistService.class);
        var reply = new MomentCommentView();
        reply.setId(12L);
        reply.setUserId("01234567");
        reply.setNickname("Nora");
        reply.setAvatarKey("avatar/nora");
        reply.setContent("历史回复");
        reply.setParentId(11L);
        reply.setReplyToUserId("10000002");
        when(service.comments(7L, "previous", 1)).thenReturn(new PageResult<>(List.of(reply), "next"));
        var storage = mock(MediaStorageService.class);
        when(storage.publicUrl("avatar/nora")).thenReturn("https://cdn.example/nora");
        var facade = new MomentFacade();
        ReflectionTestUtils.setField(facade, "moments", service);
        ReflectionTestUtils.setField(facade, "blacklist", blacklist);
        ReflectionTestUtils.setField(facade, "avatars", new AvatarUrls(mock(ProfileImageDisplayService.class), storage));
        var controller = new MomentController();
        ReflectionTestUtils.setField(controller, "moments", facade);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var viewer = new UserAccountDO();
        viewer.setUserId("10000002");
        LoginContext.set(viewer);
        try {
            mvc.perform(get("/moments/7/comments").param("cursor", "previous").param("size", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.nextCursor").value("next"))
                    .andExpect(jsonPath("$.data.items[0].userId").value("01234567"))
                    .andExpect(jsonPath("$.data.items[0].nickname").value("Nora"))
                    .andExpect(jsonPath("$.data.items[0].avatarUrl").value("https://cdn.example/nora"))
                    .andExpect(jsonPath("$.data.items[0].content").value("历史回复"))
                    .andExpect(jsonPath("$.data.items[0].parentId").value(11))
                    .andExpect(jsonPath("$.data.items[0].replyToUserId").value("10000002"))
                    .andExpect(jsonPath("$.data.items[0].interactionRestricted").doesNotHaveJsonPath());
            verifyNoInteractions(blacklist);
        } finally {
            LoginContext.clear();
        }
    }

    /** 登录游客可以查名单，客户端指定的查看人不能用于读取他人的待审头像。 */
    @Test
    void guestCanReadLikesWithPublicAvatars() throws Exception {
        var service = mock(MomentService.class);
        var images = mock(ProfileImageDisplayService.class);
        var storage = mock(MediaStorageService.class);
        var time = LocalDateTime.of(2026, 12, 31, 10, 0);
        when(service.likes(12L, "previous", 2)).thenReturn(new PageResult<>(List.of(
                new MomentLikeView(8, "01234567", "Nora", "avatar/nora", time),
                new MomentLikeView(6, "88888888", "Leo", null, time)), "next"));
        when(images.avatars("12345678", List.of("88888888"))).thenReturn(Map.of("88888888", "default"));
        when(storage.publicUrl("avatar/nora")).thenReturn("https://cdn.example/nora");
        when(storage.publicUrl("default")).thenReturn("https://cdn.example/default");
        var facade = new MomentFacade();
        ReflectionTestUtils.setField(facade, "moments", service);
        ReflectionTestUtils.setField(facade, "avatars", new AvatarUrls(images, storage));
        var controller = new MomentController();
        ReflectionTestUtils.setField(controller, "moments", facade);
        var mvc = MockMvcBuilders.standaloneSetup(controller).addInterceptors(new RegularAccountInterceptor()).build();
        var viewer = new UserAccountDO();
        viewer.setUserId("12345678");
        viewer.setAccountType(AccountType.GUEST.name());
        LoginContext.set(viewer);
        try {
            mvc.perform(post("/moments/likes").contentType(MediaType.APPLICATION_JSON).content("""
                    {"momentId":12,"cursor":"previous","size":2,"viewerUserId":"01234567"}
                    """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                    .andExpect(jsonPath("$.data.nextCursor").value("next"))
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].userId").value("01234567"))
                    .andExpect(jsonPath("$.data.items[0].nickname").value("Nora"))
                    .andExpect(jsonPath("$.data.items[0].avatarUrl").value("https://cdn.example/nora"))
                    .andExpect(jsonPath("$.data.items[0].likedAt").exists())
                    .andExpect(jsonPath("$.data.items[0].id").doesNotHaveJsonPath())
                    .andExpect(jsonPath("$.data.items[0].avatarKey").doesNotHaveJsonPath())
                    .andExpect(jsonPath("$.data.items[1].avatarUrl").value("https://cdn.example/default"));
            verify(images).avatars("12345678", List.of("88888888"));
        } finally {
            LoginContext.clear();
        }
    }

    /** 只接受请求体中的正数动态编号，参数错误不查询名单。 */
    @Test
    void likesRequireMomentId() throws Exception {
        var facade = mock(MomentFacade.class);
        var controller = new MomentController();
        ReflectionTestUtils.setField(controller, "moments", facade);
        var mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
        for (String body : List.of("{}", "{\"momentId\":0}", "{\"momentId\":-1}")) {
            mvc.perform(post("/moments/likes").param("momentId", "12").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        }
        verifyNoInteractions(facade);
    }

    /** 关注沿用 GET，好友通过请求体翻页，查看人始终取自登录上下文。 */
    @Test
    void bindsViewerAndSeparateCursors() throws Exception {
        var service = mock(MomentService.class);
        when(service.following(any())).thenReturn(new PageResult<>(List.of(), null));
        when(service.friends(any())).thenReturn(new PageResult<>(List.of(), "next"));
        var facade = new MomentFacade();
        ReflectionTestUtils.setField(facade, "moments", service);
        ReflectionTestUtils.setField(facade, "blacklist", mock(UserBlacklistService.class));
        ReflectionTestUtils.setField(facade, "presence", mock(UserPresenceService.class));
        ReflectionTestUtils.setField(facade, "avatars", mock(AvatarUrls.class));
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
