package com.voice.app.module.room.controller;

import com.voice.app.module.room.facade.RoomAdminFacade;
import com.voice.app.module.room.facade.RoomMemberFacade;
import com.voice.app.module.room.facade.RoomSessionFacade;
import com.voice.app.module.room.facade.RoomPasswordFacade;
import com.voice.app.module.room.model.request.JoinRoomDTO;
import com.voice.app.module.room.model.request.RoomKickDTO;
import com.voice.app.module.room.model.request.SetRoomPasswordDTO;
import com.voice.room.error.RoomKickException;
import com.voice.room.error.RoomPasswordException;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.app.module.room.model.request.RoomMemberQuery;
import com.voice.app.module.room.model.request.RoomSessionDTO;
import com.voice.app.module.room.model.response.RoomMemberListVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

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
 * 覆盖请求校验、房间号和统一返回结构。
 *
 * @author scx
 */
class RoomMemberControllerTest {
    /** 校验管理员请求路由。 */
    private final RoomAdminFacade adminFacade = mock(RoomAdminFacade.class);
    /** 校验进退房会话路由。 */
    private final RoomSessionFacade sessionFacade = mock(RoomSessionFacade.class);
    private final RoomMemberFacade facade = mock(RoomMemberFacade.class);
    /** 独立校验密码管理请求的转发。 */
    private final RoomPasswordFacade passwordFacade = mock(RoomPasswordFacade.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        RoomMemberController controller = new RoomMemberController();
        ReflectionTestUtils.setField(controller, "members", facade);
        RoomSessionController sessions = new RoomSessionController();
        ReflectionTestUtils.setField(sessions, "sessions", sessionFacade);
        RoomAdminController admins = new RoomAdminController();
        ReflectionTestUtils.setField(admins, "adminFacade", adminFacade);
        RoomPasswordController passwords = new RoomPasswordController();
        ReflectionTestUtils.setField(passwords, "passwords", passwordFacade);
        mvc = MockMvcBuilders.standaloneSetup(controller, admins, sessions, passwords)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    /** 前导零原样传给服务，设置接口只返回操作结果。 */
    @Test
    void passwordIsWriteOnly() throws Exception {
        mvc.perform(post("/room/password/set").contentType(MediaType.APPLICATION_JSON).content("""
                {"password":"0012"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data").doesNotExist());
        verify(passwordFacade).setPassword(new SetRoomPasswordDTO(null, "0012"));
        mvc.perform(post("/room/password/remove").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(passwordFacade).removePassword(any());
        for (String value : List.of("123", "12345", "１２３４", "ab12", "")) {
            mvc.perform(post("/room/password/set").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"password\":\"" + value + "\"}")).andExpect(status().isBadRequest());
        }
    }

    /** 房间号和用户号保留前导零，踢出成功不回查名单。 */
    @Test
    void kickValidatesRoomAndUser() throws Exception {
        for (String body : List.of("{}", "{\"roomNo\":\"0123456\"}", "{\"userId\":\"01234567\"}",
                "{\"roomNo\":\"123456\",\"userId\":\"01234567\"}",
                "{\"roomNo\":\"0123456\",\"userId\":\"1234567x\"}")) {
            mvc.perform(post("/room/kick").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(facade);
        mvc.perform(post("/room/kick").header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNo\":\"0123456\",\"userId\":\"01234567\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(facade).kick(new RoomKickDTO("0123456", "01234567"));
    }

    /** 被踢后首次申请和迟到的确认都提示实际剩余秒数。 */
    @Test
    void kickCooldownAppliesToJoinAndConfirm() throws Exception {
        when(sessionFacade.join(new JoinRoomDTO("0123456", null), null, null)).thenThrow(new RoomKickException(123));
        when(sessionFacade.confirm(new RoomSessionDTO("0123456"), "old")).thenThrow(new RoomKickException(123));
        for (String path : List.of("/room/join", "/room/join/confirm")) {
            var request = post(path).contentType(MediaType.APPLICATION_JSON).content("{\"roomNo\":\"0123456\"}");
            if (path.endsWith("/confirm")) {
                request.header("X-Room-Session-Id", "old");
            }
            mvc.perform(request).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(40323))
                    .andExpect(jsonPath("$.data.retryAfterSeconds").value(123))
                    .andExpect(jsonPath("$.data.remainingAttempts").doesNotExist());
        }
    }

    /** 密码错误和锁定分别返回剩余机会、剩余秒数。 */
    @Test
    void joinReturnsNumericRetryHints() throws Exception {
        var dto = new JoinRoomDTO("0123456", "0012");
        when(sessionFacade.join(dto, null, null)).thenThrow(RoomPasswordException.incorrect(2))
                .thenThrow(RoomPasswordException.locked(3600));
        String body = """
                {"roomNo":"0123456","password":"0012"}
                """;
        mvc.perform(post("/room/join").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(40321))
                .andExpect(jsonPath("$.data.remainingAttempts").value(2));
        mvc.perform(post("/room/join").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(40322))
                .andExpect(jsonPath("$.data.retryAfterSeconds").value(3600));
    }

    @Test
    void emptyMemberListRemainsArray() throws Exception {
        when(facade.list(any(RoomMemberQuery.class))).thenReturn(new RoomMemberListVO(List.of(), null, 2));
        mvc.perform(post("/room/members").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursor\":null,\"size\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.version").value(2))
                .andExpect(jsonPath("$.data.items").isArray());
    }

    /** 管理员名单不需要请求体，变更操作只需目标用户号。 */
    @Test
    void adminRequestsDoNotNeedRoomNumber() throws Exception {
        mvc.perform(post("/room/admins")).andExpect(status().isOk());
        verify(adminFacade).admins(null);
        mvc.perform(post("/room/admin/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"12345678\"}"))
                .andExpect(status().isOk());
        verify(adminFacade).addAdmin(new com.voice.app.module.room.model.request.RoomAdminDTO(null, "12345678"));
    }

    @Test
    void rejectsBlankRoomBeforeCallingFacade() throws Exception {
        mvc.perform(post("/room/members").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNo\":\"\",\"size\":20}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/room/join").contentType(MediaType.APPLICATION_JSON).content("{\"roomNo\":\"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(facade, sessionFacade);
    }

    @Test
    void leaveUsesClientRoomSessionOnly() throws Exception {
        mvc.perform(post("/room/leave").header("X-Room-Session-Id", "room-session").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNo\":\"0123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        verify(sessionFacade).leave(new RoomSessionDTO("0123456"), "room-session");
    }

    @Test
    void currentNeedsNoBody() throws Exception {
        when(sessionFacade.current()).thenReturn(null);
        mvc.perform(get("/room/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        verify(sessionFacade).current();
    }
}
