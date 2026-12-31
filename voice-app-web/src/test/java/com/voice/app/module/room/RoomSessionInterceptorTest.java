package com.voice.app.module.room;

import com.voice.app.context.RoomContext;
import com.voice.app.module.room.controller.RoomAdminController;
import com.voice.app.module.room.controller.RoomController;
import com.voice.app.module.room.controller.RoomMemberController;
import com.voice.app.module.room.controller.RoomPasswordController;
import com.voice.app.module.room.controller.RoomSessionController;
import com.voice.app.module.room.facade.RoomSessionFacade;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.room.enums.RoomRole;
import com.voice.room.model.command.RoomSessionCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.method.HandlerMethod;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 对真实控制器方法验证会话、角色和请求线程清理。
 *
 * @author scx
 */
class RoomSessionInterceptorTest {
    private final RoomSessionFacade facade = mock(RoomSessionFacade.class);
    private final RoomSessionInterceptor interceptor = new RoomSessionInterceptor();
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(interceptor, "sessions", facade);
    }

    @AfterEach
    void clear() {
        RoomContext.clear();
    }

    private HandlerMethod handler(String name) {
        Object controller = switch (name) {
            case "join", "current", "confirm", "leave" -> new RoomSessionController();
            case "setPassword", "removePassword" -> new RoomPasswordController();
            case "admins", "addAdmin", "removeAdmin" -> new RoomAdminController();
            case "dissolve" -> new RoomController();
            default -> new RoomMemberController();
        };
        return new HandlerMethod(controller, Arrays.stream(controller.getClass().getDeclaredMethods())
                .filter(method -> name.equals(method.getName())).findFirst().orElseThrow());
    }

    private RoomContext context(RoomRole role) {
        return new RoomContext(new RoomSessionCommand("0123456", "12345678", "login", "sid", "REGULAR", "NORMAL"), role);
    }

    /**
     * 模拟在仅房主可用的控制器中声明更宽的权限。
     *
     * @author scx
     */
    @RequireRoomSession(roles = RoomRole.OWNER)
    static class OwnerOnly {
        /** 方法允许管理员也不能解除类级限制。 */
        @RequireRoomSession(roles = {RoomRole.ADMIN, RoomRole.OWNER})
        public void manage() {
            // 仅用作拦截器的处理方法。
        }
    }

    /** 两层权限取交集。 */
    @Test
    void methodCannotRelaxControllerRule() throws NoSuchMethodException {
        HandlerMethod action = new HandlerMethod(new OwnerOnly(), OwnerOnly.class.getMethod("manage"));
        request.addHeader(RequireRoomSession.HEADER, "sid");
        when(facade.requireSession("sid")).thenReturn(context(RoomRole.ADMIN));
        assertThrows(BizException.class, () -> interceptor.preHandle(request, response, action));
        assertThrows(BizException.class, RoomContext::require);
    }

    @Test
    void entryCurrentConfirmAndLeaveUseTheirOwnRules() {
        for (String name : new String[]{"join", "current", "confirm", "leave"}) {
            assertTrue(interceptor.preHandle(request, response, handler(name)));
        }
        verifyNoInteractions(facade);
    }

    @Test
    void rejectsMissingAndRepeatedHeaders() {
        for (String name : new String[]{"list", "kick", "admins", "addAdmin", "removeAdmin", "dissolve"}) {
            assertThrows(BizException.class, () -> interceptor.preHandle(request, response, handler(name)));
        }
        request.addHeader(RequireRoomSession.HEADER, "sid");
        request.addHeader(RequireRoomSession.HEADER, "other");
        assertThrows(BizException.class, () -> interceptor.preHandle(request, response, handler("list")));
        verifyNoInteractions(facade);
    }

    @Test
    void rejectsStaleSessionWithoutLeakingContext() {
        request.addHeader(RequireRoomSession.HEADER, "sid");
        when(facade.requireSession("sid")).thenThrow(new BizException(ErrorCode.BAD_REQUEST));
        assertThrows(BizException.class, () -> interceptor.preHandle(request, response, handler("list")));
        assertThrows(BizException.class, RoomContext::require);
    }

    /** 即使缓存仍保留房主身份，游客也不可执行管理操作。 */
    @Test
    void guestCannotUseOwnerRole() {
        request.addHeader(RequireRoomSession.HEADER, "sid");
        RoomSessionCommand user = new RoomSessionCommand("0123456", "12345678", "login", "sid", "GUEST", "INCOMPLETE");
        when(facade.requireSession("sid")).thenReturn(new RoomContext(user, RoomRole.OWNER));
        var ex = assertThrows(BizException.class, () -> interceptor.preHandle(request, response, handler("addAdmin")));
        assertEquals(ErrorCode.GUEST_RESTRICTED, ex.errorCode());
        assertThrows(BizException.class, RoomContext::require);
    }

    /** 密码管理和踢出成员只允许当前房间的房主和管理员。 */
    @Test
    void managersCanChangePasswordAndKick() {
        request.addHeader(RequireRoomSession.HEADER, "sid");
        for (RoomRole role : RoomRole.values()) {
            when(facade.requireSession("sid")).thenReturn(context(role));
            for (String name : new String[]{"setPassword", "removePassword", "kick"}) {
                if (role == RoomRole.OWNER || role == RoomRole.ADMIN) {
                    assertTrue(interceptor.preHandle(request, response, handler(name)));
                    interceptor.afterCompletion(request, response, handler(name), null);
                } else {
                    var ex = assertThrows(BizException.class, () -> interceptor.preHandle(request, response, handler(name)));
                    assertEquals(role == RoomRole.GUEST ? ErrorCode.GUEST_RESTRICTED : ErrorCode.ROOM_PERMISSION_DENIED,
                            ex.errorCode());
                }
            }
        }
    }

    @Test
    void onlyOwnerCanManageAdministratorsOrDissolve() {
        request.addHeader(RequireRoomSession.HEADER, "sid");
        for (RoomRole role : RoomRole.values()) {
            when(facade.requireSession("sid")).thenReturn(context(role));
            assertTrue(interceptor.preHandle(request, response, handler("list")));
            assertEquals(role, RoomContext.require().getRoomRole());
            interceptor.afterCompletion(request, response, handler("list"), new IllegalStateException());
            assertThrows(BizException.class, RoomContext::require);
            for (String name : new String[]{"addAdmin", "removeAdmin", "dissolve"}) {
                if (role == RoomRole.OWNER) {
                    assertTrue(interceptor.preHandle(request, response, handler(name)));
                    assertEquals("0123456", RoomContext.require().getRoomNo());
                    interceptor.afterConcurrentHandlingStarted(request, response, handler(name));
                } else {
                    BizException ex = assertThrows(BizException.class, () -> interceptor.preHandle(request, response, handler(name)));
                    assertEquals(role == RoomRole.GUEST ? ErrorCode.GUEST_RESTRICTED : ErrorCode.ROOM_PERMISSION_DENIED,
                            ex.errorCode());
                }
                assertThrows(BizException.class, RoomContext::require);
            }
        }
    }
}
