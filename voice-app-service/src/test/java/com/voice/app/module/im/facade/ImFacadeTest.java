package com.voice.app.module.im.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.im.model.response.ImChatPermissionVO;
import com.voice.app.module.im.model.response.ImCredentialVO;
import com.voice.app.module.im.model.response.ImProfileVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.im.model.ImCredential;
import com.voice.user.im.model.ImProfileView;
import com.voice.user.im.service.ImAccountService;
import com.voice.user.service.UserPresenceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 凭证只签当前登录账号。资料接口把头像键换成地址。
 *
 * @author scx
 */
class ImFacadeTest {
    private final ImAccountService imAccounts = mock(ImAccountService.class);
    private final MediaStorageService storage = mock(MediaStorageService.class);
    private final UserPresenceService presence = mock(UserPresenceService.class);
    private final ImFacade facade = new ImFacade();

    @BeforeEach
    void inject() {
        ReflectionTestUtils.setField(facade, "imAccounts", imAccounts);
        var images = mock(com.voice.user.service.ProfileImageDisplayService.class);
        when(images.avatars("37261948", List.of("37261948"))).thenReturn(java.util.Map.of("37261948", "a.png"));
        ReflectionTestUtils.setField(facade, "avatars", new com.voice.app.module.user.facade.AvatarUrls(images, storage));
        ReflectionTestUtils.setField(facade, "blacklist", mock(com.voice.user.service.UserBlacklistService.class));
        ReflectionTestUtils.setField(facade, "presence", presence);
        UserAccountDO me = new UserAccountDO();
        me.setId(9L);
        me.setUserId("37261948");
        LoginContext.set(me);
    }

    @AfterEach
    void clearLogin() {
        LoginContext.clear();
    }

    @Test
    void credentialUsesCurrentAccountOnly() {
        when(imAccounts.credential(any())).thenReturn(
                new ImCredential("app", "u9", "token", 1767484800000L));
        ImCredentialVO vo = facade.credential();
        assertEquals("u9", vo.imUserId());
        assertEquals("token", vo.token());
        verify(imAccounts).credential(LoginContext.current());
    }

    @Test
    void credentialRequiresLogin() {
        LoginContext.clear();
        BizException ex = assertThrows(BizException.class, facade::credential);
        assertEquals(ErrorCode.UNAUTHORIZED, ex.errorCode());
        verify(imAccounts, never()).credential(any());
    }

    /** 历史会话仍有昵称与头像，不向在线服务查询受限账号。 */
    @Test
    void restrictedProfilePreservesConversationWithoutOnline() {
        var blacklist = mock(com.voice.user.service.UserBlacklistService.class);
        ReflectionTestUtils.setField(facade, "blacklist", blacklist);
        when(blacklist.restrictedUsers("37261948", List.of("10000002"))).thenReturn(java.util.Set.of("10000002"));
        when(imAccounts.profiles(List.of("10000002"))).thenReturn(
                List.of(new ImProfileView("10000002", "u10000002", "Nora", "a.png")));
        var view = facade.profiles(List.of("10000002")).getFirst();
        assertEquals("Nora", view.nickname());
        assertEquals(Boolean.TRUE, view.interactionRestricted());
        org.junit.jupiter.api.Assertions.assertNull(view.online());
        org.mockito.Mockito.verifyNoInteractions(presence);
    }

    @Test
    void profilesFillAvatarAndOnline() {
        when(imAccounts.profiles(List.of("37261948"))).thenReturn(
                List.of(new ImProfileView("37261948", "u37261948", "Nora", "a.png")));
        when(presence.batchIsOnline(List.of("37261948"))).thenReturn(Map.of("37261948", true));
        when(storage.publicUrl("a.png")).thenReturn("https://cdn.example/a.png");
        List<ImProfileVO> views = facade.profiles(List.of("37261948"));
        assertEquals(1, views.size());
        assertEquals("u37261948", views.getFirst().imUserId());
        assertEquals("https://cdn.example/a.png", views.getFirst().avatarUrl());
        assertTrue(views.getFirst().online());
    }

    @Test
    void chatPermissionReturnsAllowedWithoutProfile() {
        ImChatPermissionVO vo = facade.chatPermission("18392047");
        assertTrue(vo.allowed());
        verify(imAccounts).chatPermission(LoginContext.current(), "18392047");
        verify(storage, never()).publicUrl(any());
        verify(presence, never()).isOnline(any());
    }

    @Test
    void chatPermissionRequiresLogin() {
        LoginContext.clear();
        BizException ex = assertThrows(BizException.class, () -> facade.chatPermission("18392047"));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.errorCode());
        verify(imAccounts, never()).chatPermission(any(), any());
    }
}
