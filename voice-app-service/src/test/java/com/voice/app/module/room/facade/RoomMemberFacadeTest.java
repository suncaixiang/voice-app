package com.voice.app.module.room.facade;

import com.voice.room.service.RoomSessionService;
import com.voice.room.service.RoomPasswordService;
import com.voice.app.context.LoginContext;
import com.voice.app.context.RoomContext;
import com.voice.app.module.room.model.request.CreateRoomDTO;
import com.voice.app.module.room.model.request.DissolveRoomDTO;
import com.voice.app.module.room.model.request.RoomKickDTO;
import com.voice.app.module.room.model.request.RoomMemberQuery;
import com.voice.app.module.room.model.request.RoomSessionDTO;
import com.voice.app.module.room.model.response.RoomMemberListVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.enums.RoomRole;
import com.voice.room.model.RoomListQuery;
import com.voice.room.model.RoomMemberPageView;
import com.voice.room.model.RoomMemberView;
import com.voice.room.model.RoomSessionView;
import com.voice.room.model.RoomView;
import com.voice.room.model.command.CreateRoomCommand;
import com.voice.room.model.command.RoomSessionCommand;
import com.voice.room.service.RoomMemberService;
import com.voice.room.service.RoomDissolveService;
import com.voice.room.service.RoomService;
import com.voice.user.dataobject.UserAccountDO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录会话隔离和客户端名单转换。
 *
 * @author scx
 */
class RoomMemberFacadeTest {
    private final RoomSessionService sessionService = mock(RoomSessionService.class);
    private final RoomPasswordService passwordService = mock(RoomPasswordService.class);
    private final RoomMemberService members = mock(RoomMemberService.class);
    private final MediaStorageService storage = mock(MediaStorageService.class);
    /** 会话操作独立绑定登录上下文。 */
    private final RoomSessionFacade sessions = new RoomSessionFacade();
    private final RoomMemberFacade facade = new RoomMemberFacade();

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(sessions, "sessionService", sessionService);
        ReflectionTestUtils.setField(facade, "members", members);
        var images = mock(com.voice.user.service.ProfileImageDisplayService.class);
        when(images.avatars("01234567", List.of("01234567"))).thenReturn(java.util.Map.of("01234567", "avatar/a.jpg"));
        ReflectionTestUtils.setField(facade, "avatars", new com.voice.app.module.user.facade.AvatarUrls(images, storage));
        UserAccountDO user = new UserAccountDO();
        user.setUserId("01234567");
        user.setAccountType("REGULAR");
        user.setStatus("NORMAL");
        LoginContext.set(user, "login-session");
    }

    @AfterEach
    void clear() {
        RoomContext.clear();
        LoginContext.clear();
    }

    /**
     * 模拟未来增加客户端同名字段的请求。
     *
     * @author scx
     */
    public static class ExtendedRoomRequest extends CreateRoomDTO {
        /** 不能作为实际房主。 */
        public String getOwnerUserId() {
            return "99999999";
        }

        /** 不允许客户端授予后台代建能力。 */
        public boolean isAdminCreate() {
            return true;
        }
    }

    /** 操作人只取已确认的房间会话，旧页面提交其他房间号不能触发踢出。 */
    @Test
    void kickBindsConfirmedOperatorAndRejectsOtherRoom() {
        var operator = new RoomSessionCommand("0123456", "01234567", "login-session", "sid", "REGULAR", "NORMAL");
        RoomContext.set(new RoomContext(operator, RoomRole.ADMIN));
        assertEquals(ErrorCode.ROOM_SESSION_MISMATCH, assertThrows(BizException.class,
                () -> facade.kick(new RoomKickDTO("0123457", "01234568"))).errorCode());
        Mockito.verifyNoInteractions(members);
        facade.kick(new RoomKickDTO("0123456", "01234568"));
        verify(members).kick(operator, "01234568");
        Mockito.verifyNoMoreInteractions(members);
    }

    /** 子类的房间号不参与普通列表过滤，继承的游标和页大小仍应保留。 */
    @Test
    void copiesInheritedCursor() {
        RoomMemberQuery request = new RoomMemberQuery();
        request.setRoomNo("0123456");
        request.setCursor("next");
        request.setSize(15);
        RoomListQuery query = request.clone(RoomListQuery.class);
        assertEquals("next", query.getCursor());
        assertEquals(15, query.getSize());
    }

    /** 创建请求只复制展示字段，房主及代建权限由服务端确定。 */
    @Test
    void createBindsLoggedInOwner() {
        RoomFacade room = new RoomFacade();
        RoomService rooms = mock(RoomService.class);
        ReflectionTestUtils.setField(room, "rooms", rooms);
        ReflectionTestUtils.setField(room, "storage", storage);
        when(rooms.create(ArgumentMatchers.any())).thenReturn(new RoomView());
        // 即使未来请求出现同名属性，服务端仍要覆盖身份和代建标志。
        CreateRoomDTO request = new ExtendedRoomRequest();
        request.setRoomName("Night Talk");
        request.setCoverKey("cover");
        request.setIntroduction("hello");
        room.create(request);

        // 不传背景时保留空值，由客户端选择默认图。
        ArgumentCaptor<CreateRoomCommand> captor = ArgumentCaptor.forClass(CreateRoomCommand.class);
        verify(rooms).create(captor.capture());
        CreateRoomCommand command = captor.getValue();
        assertEquals("01234567", command.getOwnerUserId());
        verify(rooms, org.mockito.Mockito.never()).createByAdmin(ArgumentMatchers.any(), ArgumentMatchers.anyLong());
        assertEquals("Night Talk", command.getRoomName());
        assertEquals("cover", command.getCoverKey());
        assertEquals("hello", command.getIntroduction());
        assertNull(command.getBackgroundKey());
    }

    @Test
    void distinguishesLoginFromRoomSession() {
        sessions.leave(new RoomSessionDTO("0123456"), "room-session");
        verify(sessionService).leave(new RoomSessionCommand(
                "0123456", "01234567", "login-session", "room-session", "REGULAR", "NORMAL"));
        LoginContext.clear();
        assertThrows(BizException.class, LoginContext::requireSessionId);
    }

    /** 登录快照只读取一次，房间号和角色只使用 Core 的确认结果。 */
    @Test
    void contextUsesVerifiedRoomAndOriginalLogin() {
        var login = new RoomSessionCommand(null, "01234567", "login-session", "sid", "REGULAR", "NORMAL");
        when(sessionService.requireSession(login)).thenAnswer(invocation -> {
            // 模拟校验期间上下文已被清理，不能再次读取并混用其他登录身份。
            LoginContext.clear();
            return new RoomSessionView("0123456", "sid", RoomRole.ADMIN, true,
                    3, 1, 12, null, null, null, null);
        });
        RoomContext context = sessions.requireSession("sid");
        assertEquals("0123456", context.getRoomNo());
        assertEquals(RoomRole.ADMIN, context.getRoomRole());
        assertEquals("01234567", context.getUserId());
        assertEquals("login-session", context.getOperator().loginSessionId());
        assertEquals("sid", context.getOperator().sessionId());
        verify(sessionService).requireSession(login);
    }

    /** 匿名访问、仅有账号以及完整设备登录的要求彼此独立。 */
    @Test
    void clearsAccountAndSessionTogether() {
        LoginContext.set(LoginContext.require());
        assertEquals("01234567", LoginContext.requireUserId());
        assertThrows(BizException.class, LoginContext::requireSession);
        LoginContext.clear();
        assertNull(LoginContext.currentUserId());
        assertThrows(BizException.class, LoginContext::requireUserId);
    }

    @Test
    void currentWithoutConfirmedRoomIsEmpty() {
        assertNull(sessions.current());
        verify(sessionService).current(new RoomSessionCommand(null, "01234567", "login-session", null, "REGULAR", "NORMAL"));
    }

    @Test
    void rendersPublicAvatarAndJoinedAt() {
        RoomMemberView row = new RoomMemberView("01234567", "Nora", "avatar/a.jpg", RoomRole.ADMIN, true, 0L);
        when(members.list("0123456", null, 20)).thenReturn(new RoomMemberPageView(18L, List.of(row), null));
        when(storage.publicUrl("avatar/a.jpg")).thenReturn("https://cdn/avatar/a.jpg");
        RoomMemberQuery query = new RoomMemberQuery();
        // 新请求只传分页参数，房间号从已验证会话读取。
        query.setSize(20);
        RoomContext.set(new RoomContext(new RoomSessionCommand("0123456", "01234567", "login-session",
                "room-session", "REGULAR", "NORMAL"), RoomRole.ADMIN));
        RoomMemberListVO result = facade.list(query);
        assertEquals(18, result.version());
        assertEquals("ADMIN", result.items().getFirst().roomRole());
        assertEquals("https://cdn/avatar/a.jpg", result.items().getFirst().avatarUrl());
        assertEquals(LocalDateTime.of(1970, 1, 1, 3, 0), result.items().getFirst().joinedAt());
    }

    @Test
    void deniesDifferentRoomEvenWhenCallerIsOwner() {
        RoomContext.set(new RoomContext(new RoomSessionCommand("0123456", "01234567", "login-session",
                "room-session", "REGULAR", "NORMAL"), RoomRole.OWNER));
        RoomMemberQuery query = new RoomMemberQuery();
        query.setRoomNo("7654321");
        assertThrows(BizException.class, () -> facade.list(query));
        Mockito.verifyNoInteractions(members, sessionService);
    }

    /** 房外及跨房解散均不能进入核心业务，合法请求传递原会话。 */
    /** 改密身份和房间来自当前会话，客户端携带不同房间号时拒绝操作。 */
    @Test
    void passwordChangesUseRoomContext() {
        var passwords = new RoomPasswordFacade();
        ReflectionTestUtils.setField(passwords, "passwordService", passwordService);
        var operator = new RoomSessionCommand("0123456", "01234567", "login", "sid", "REGULAR", "NORMAL");
        RoomContext.set(new RoomContext(operator, RoomRole.ADMIN));
        passwords.setPassword(new com.voice.app.module.room.model.request.SetRoomPasswordDTO(null, "0012"));
        verify(passwordService).setPassword(operator, "0012");
        var other = new com.voice.app.module.room.model.request.RemoveRoomPasswordDTO("7654321");
        assertEquals(ErrorCode.ROOM_SESSION_MISMATCH,
                assertThrows(BizException.class, () -> passwords.removePassword(other)).errorCode());
    }

    @Test
    void dissolveRequiresMatchingRoomContext() {
        RoomFacade room = new RoomFacade();
        RoomDissolveService rooms = mock(RoomDissolveService.class);
        ReflectionTestUtils.setField(room, "dissolutions", rooms);
        DissolveRoomDTO request = new DissolveRoomDTO("0123456");
        assertEquals(ErrorCode.ROOM_NOT_JOINED, assertThrows(BizException.class, () -> room.dissolve(request)).errorCode());

        // 当前房主不能用本房会话解散另一个房间。
        RoomSessionCommand owner = new RoomSessionCommand("0123456", "01234567", "login", "sid", "REGULAR", "NORMAL");
        RoomContext.set(new RoomContext(owner, RoomRole.OWNER));
        assertEquals(ErrorCode.ROOM_SESSION_MISMATCH, assertThrows(BizException.class,
                () -> room.dissolve(new DissolveRoomDTO("7654321"))).errorCode());
        Mockito.verifyNoInteractions(rooms);
        room.dissolve(request);
        verify(rooms).apply(owner);
    }

    @Test
    void missingHeaderCannotConfirmOrLeave() {
        RoomSessionDTO room = new RoomSessionDTO("0123456");
        assertThrows(BizException.class, () -> sessions.confirm(room, null));
        assertThrows(BizException.class, () -> sessions.leave(room, " "));
        Mockito.verifyNoInteractions(members, sessionService);
    }
}
