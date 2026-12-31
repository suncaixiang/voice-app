package com.voice.app.module.user.controller;

import com.voice.app.module.user.facade.UserBlacklistFacade;
import com.voice.user.service.UserBlacklistService;
import com.voice.user.model.RelationState;
import org.springframework.http.MediaType;
import com.voice.app.context.LoginContext;
import com.voice.app.module.user.facade.AvatarUrls;
import com.voice.app.module.user.facade.RelationFacade;
import com.voice.common.api.PageResult;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.model.RelationListQuery;
import com.voice.user.model.RelationListResult;
import com.voice.user.service.UserPresenceService;
import com.voice.user.service.UserRelationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证三个名单入口的关键词、继承的游标参数和登录账号边界。
 *
 * @author scx
 */
class UserRelationControllerTest {
    /** 黑名单操作与双向权限快照。 */
    private final UserBlacklistService blocks = mock(UserBlacklistService.class);
    /** 拦截实际传入 Core 的查询条件。 */
    private final UserRelationService relations = mock(UserRelationService.class);
    /** 保留真实的请求绑定和 Facade 参数转换。 */
    private MockMvc mvc;

    /** 隔离头像与在线状态，验证名单请求本身。 */
    @BeforeEach
    void setup() {
        var facade = new RelationFacade();
        setField(facade, "relations", relations);
        setField(facade, "blacklist", blocks);
        var blockFacade = new UserBlacklistFacade();
        setField(blockFacade, "service", blocks);
        setField(blockFacade, "avatars", mock(AvatarUrls.class));
        var blacklist = new UserBlacklistController();
        setField(blacklist, "facade", blockFacade);
        setField(facade, "presence", mock(UserPresenceService.class));
        setField(facade, "avatars", mock(AvatarUrls.class));
        var controller = new UserRelationController();
        setField(controller, "relations", facade);
        mvc = MockMvcBuilders.standaloneSetup(controller, blacklist).setControllerAdvice(new GlobalExceptionHandler()).build();
        var viewer = new UserAccountDO();
        viewer.setUserId("10000001");
        LoginContext.set(viewer);
    }

    /** 避免登录身份影响其他用例。 */
    @AfterEach
    void clearLogin() {
        LoginContext.clear();
    }

    /** 游客可操作自己的方向，响应不能伪装成好友，也不能暴露对方拉黑标记。 */
    @Test
    void guestOwnsOnlyOneDirection() throws Exception {
        LoginContext.require().setAccountType("GUEST");
        String body = "{\"userId\":\"01234567\"}";
        for (String action : List.of("add", "remove")) {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/user/blacklist/" + action)
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        }
        org.mockito.Mockito.verify(blocks).add("10000001", "01234567");
        org.mockito.Mockito.verify(blocks).remove("10000001", "01234567");
        when(blocks.state("10000001", "01234567")).thenReturn(new RelationState(false, false, false, true));
        mvc.perform(get("/user/relation").param("userId", "01234567"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.relationStatus").value(0))
                .andExpect(jsonPath("$.data.blockedByMe").value(false))
                .andExpect(jsonPath("$.data.interactionRestricted").value(true))
                .andExpect(jsonPath("$.data.blockedByPeer").doesNotExist());
        when(blocks.list("10000001", null, 1)).thenReturn(new PageResult<>(List.of(), null));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/user/blacklist/list")
                .contentType(MediaType.APPLICATION_JSON).content("{\"size\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
        LoginContext.clear();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/user/blacklist/add")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
    }

    /** 关键词是字符串，前导零应保留，额外传来的 userId 不能改变名单归属。 */
    @Test
    void bindsKeywordAndPagingForCurrentViewer() throws Exception {
        var page = RelationListResult.of(new PageResult<>(List.of(), "next"), null);
        when(relations.listFollowing(any())).thenReturn(page);
        when(relations.listFollower(any())).thenReturn(page);
        when(relations.listFriend(any())).thenReturn(page);
        for (String path : List.of("/user/following", "/user/follower", "/user/friend")) {
            mvc.perform(get(path).param("keyword", " 0012 ").param("userId", "99999999")
                            .param("cursor", "previous").param("size", "8"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.nextCursor").value("next"))
                    .andExpect(jsonPath("$.data.items").isEmpty());
        }
        var capture = ArgumentCaptor.forClass(RelationListQuery.class);
        verify(relations).listFollowing(capture.capture());
        verify(relations).listFollower(capture.capture());
        verify(relations).listFriend(capture.capture());
        for (var query : capture.getAllValues()) {
            assertEquals("10000001", query.getUserId());
            assertEquals("0012", query.getKeyword());
            assertEquals("previous", query.getCursor());
            assertEquals(8, query.getSize());
        }
    }

    /** 旧客户端不带关键词和分页参数时仍按默认规则加载首页。 */
    @Test
    void supportsRequestsWithoutKeyword() throws Exception {
        when(relations.listFriend(any())).thenReturn(RelationListResult.of(new PageResult<>(List.of(), null), null));
        mvc.perform(get("/user/friend")).andExpect(status().isOk());
        var capture = ArgumentCaptor.forClass(RelationListQuery.class);
        verify(relations).listFriend(capture.capture());
        assertNull(capture.getValue().getKeyword());
        assertNull(capture.getValue().getCursor());
        assertNull(capture.getValue().getSize());
    }

    /** 未登录不能通过搜索读取任何人的名单。 */
    @Test
    void searchRequiresLogin() throws Exception {
        LoginContext.clear();
        mvc.perform(get("/user/follower").param("keyword", "小雨"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(40100));
        verifyNoInteractions(relations);
    }
}
