package com.voice.app.module.user.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.module.room.RoomSessionInterceptor;
import com.voice.app.module.user.facade.UserFacade;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.common.api.PageResult;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountStatus;
import com.voice.user.model.OnlineUserView;
import com.voice.user.service.UserPresenceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证全站在线列表的登录边界、游标和可公开展示的字段。
 *
 * @author scx
 */
class OnlineUserControllerTest {
    /** 实际接入的用户门面。 */
    private final UserFacade facade = new UserFacade();
    /** 全站在线名单。 */
    private final UserPresenceService presence = mock(UserPresenceService.class);
    /** 请求经过真实房间拦截器。 */
    private MockMvc mvc;

    /** 隔离外部存储，保留控制器、门面和展示转换。 */
    @BeforeEach
    void setup() {
        var storage = mock(MediaStorageService.class);
        when(storage.publicUrl(anyString())).thenAnswer(call -> "https://cdn.example/" + call.getArgument(0));
        ReflectionTestUtils.setField(facade, "presence", presence);
        ReflectionTestUtils.setField(facade, "storage", storage);
        var images = mock(com.voice.user.service.ProfileImageDisplayService.class);
        ReflectionTestUtils.setField(facade, "avatars", new com.voice.app.module.user.facade.AvatarUrls(images, storage));
        var controller = new UserAccountController();
        ReflectionTestUtils.setField(controller, "users", facade);
        mvc = MockMvcBuilders.standaloneSetup(controller).addInterceptors(new RoomSessionInterceptor()).build();
    }

    /** 无论谁发起拉黑，访客都无法继续通过主页查询对方的在线状态。 */
    @Test
    void deniesRestrictedProfileBeforePresence() {
        var viewer = new com.voice.user.dataobject.UserAccountDO();
        viewer.setUserId("10000001");
        LoginContext.set(viewer);
        var target = new com.voice.user.dataobject.UserAccountDO();
        target.setUserId("10000002");
        target.setStatus("NORMAL");
        var accounts = mock(com.voice.user.service.AccountService.class);
        var blacklist = mock(com.voice.user.service.UserBlacklistService.class);
        ReflectionTestUtils.setField(facade, "accounts", accounts);
        ReflectionTestUtils.setField(facade, "blacklist", blacklist);
        when(accounts.getByUserId("10000002")).thenReturn(target);
        for (boolean mine : List.of(true, false)) {
            when(blacklist.state("10000001", "10000002"))
                    .thenReturn(new com.voice.user.model.RelationState(false, false, mine, !mine));
            var error = org.junit.jupiter.api.Assertions.assertThrows(com.voice.common.error.BizException.class,
                    () -> facade.account("10000002"));
            org.junit.jupiter.api.Assertions.assertEquals(com.voice.common.error.ErrorCode.NOT_FOUND, error.errorCode());
        }
        verifyNoInteractions(presence);
    }

    /** 每次请求使用独立的查看人。 */
    @AfterEach
    void clear() {
        LoginContext.clear();
    }

    /** 未登录或请求体缺失时不得读取任何人的在线信息。 */
    @Test
    void requiresLoginAndRequestBody() throws Exception {
        assertEquals(ErrorCode.UNAUTHORIZED, assertThrows(BizException.class, () -> facade.online(new CursorParam())).errorCode());
        mvc.perform(post("/user/online").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
        verifyNoInteractions(presence);
    }

    /** 查看人和状态由登录上下文绑定，客户端只接收布尔值，无需判断关系码。 */
    @Test
    void usesAuthenticatedViewerAndOnlyReturnsPublicFields() throws Exception {
        var viewer = new UserAccountDO();
        viewer.setUserId("12345678");
        viewer.setStatus(AccountStatus.NORMAL.name());
        LoginContext.set(viewer);
        var member = new OnlineUserView("01234567", "Nora", "avatar.jpg", "FEMALE", 24,
                "SA", "flag.jpg", true);
        var guest = new OnlineUserView("12340000", "Guest", null, null, null, null, null, false);
        when(presence.onlineUsers("12345678", "NORMAL", "previous", 2))
                .thenReturn(new PageResult<>(List.of(member, guest), "next"));
        mvc.perform(post("/user/online").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"99999999","status":"INCOMPLETE","cursor":"previous","size":2}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nextCursor").value("next"))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].userId").value("01234567"))
                .andExpect(jsonPath("$.data.items[0].nickname").value("Nora"))
                .andExpect(jsonPath("$.data.items[0].avatarUrl").value("https://cdn.example/avatar.jpg"))
                .andExpect(jsonPath("$.data.items[0].gender").value("FEMALE"))
                .andExpect(jsonPath("$.data.items[0].age").value(24))
                .andExpect(jsonPath("$.data.items[0].countryCode").value("SA"))
                .andExpect(jsonPath("$.data.items[0].countryFlagUrl").value("https://cdn.example/flag.jpg"))
                .andExpect(jsonPath("$.data.items[0].followable").isBoolean())
                .andExpect(jsonPath("$.data.items[0].followable").value(true))
                .andExpect(jsonPath("$.data.items[0].relationStatus").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.items[0].roomNo").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.items[0].birthDate").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].sessionId").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].avatarKey").doesNotExist())
                .andExpect(jsonPath("$.data.items[1].age").isEmpty())
                .andExpect(jsonPath("$.data.items[1].followable").isBoolean())
                .andExpect(jsonPath("$.data.items[1].followable").value(false))
                .andExpect(jsonPath("$.data.items[1].relationStatus").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.items[1].roomNo").doesNotHaveJsonPath());
    }
}
