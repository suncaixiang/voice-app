package com.voice.app.module.room.controller;

import com.voice.app.context.RoomContext;
import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.RoomSessionInterceptor;
import com.voice.app.module.room.facade.RoomBackgroundFacade;
import com.voice.app.module.room.facade.RoomSessionFacade;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.room.enums.RoomRole;
import com.voice.room.model.command.RoomSessionCommand;
import com.voice.room.service.RoomBackgroundService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证更换房间背景图的请求校验、会话绑定和角色限制。
 *
 * @author scx
 */
class RoomBackgroundControllerTest {
    /** 图库提供的对象键。 */
    private static final String KEY = "admin/20261215/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.jpg";
    /** 服务端确认的操作人及所在房间。 */
    private final RoomSessionCommand operator = new RoomSessionCommand("0123456", "12345678", "login", "sid", "REGULAR", "NORMAL");
    /** 模拟已确认的会话。 */
    private final RoomSessionFacade sessions = mock(RoomSessionFacade.class);
    /** 核对传给 Core 的操作人和背景图。 */
    private final RoomBackgroundService rooms = mock(RoomBackgroundService.class);
    /** 使用实际控制器、拦截器及 Facade。 */
    private MockMvc mvc;

    /** 只隔离会话来源和最终写入。 */
    @BeforeEach
    void setup() {
        var interceptor = new RoomSessionInterceptor();
        ReflectionTestUtils.setField(interceptor, "sessions", sessions);
        var facade = new RoomBackgroundFacade();
        ReflectionTestUtils.setField(facade, "backgroundService", rooms);
        var controller = new RoomBackgroundController();
        ReflectionTestUtils.setField(controller, "backgroundFacade", facade);
        mvc = MockMvcBuilders.standaloneSetup(controller).addInterceptors(interceptor)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    /** 不传房间号时使用已确认的当前房间。 */
    @ParameterizedTest
    @EnumSource(value = RoomRole.class, names = {"OWNER", "ADMIN"})
    void managersCanChangeBackground(RoomRole role) throws Exception {
        when(sessions.requireSession("sid")).thenReturn(new RoomContext(operator, role));
        mvc.perform(change("{\"backgroundKey\":\"" + KEY + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(rooms).setBackground(operator, KEY);
    }

    /** 普通成员和游客不能换图。 */
    @ParameterizedTest
    @EnumSource(value = RoomRole.class, names = {"MEMBER", "GUEST"})
    void rejectsOtherRoles(RoomRole role) throws Exception {
        when(sessions.requireSession("sid")).thenReturn(new RoomContext(operator, role));
        mvc.perform(change("{\"backgroundKey\":\"" + KEY + "\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(role == RoomRole.GUEST ? 40316 : 40314));
        verifyNoInteractions(rooms);
    }

    /** 未携带会话、跨房或遗漏背景键时禁止写入。 */
    @Test
    void rejectsMissingSessionWrongRoomAndInvalidKey() throws Exception {
        mvc.perform(post("/room/background/set").contentType(MediaType.APPLICATION_JSON)
                .content("{\"backgroundKey\":\"" + KEY + "\"}")).andExpect(status().isBadRequest());
        verifyNoInteractions(sessions);
        when(sessions.requireSession("sid")).thenReturn(new RoomContext(operator, RoomRole.ADMIN));
        mvc.perform(change("{\"roomNo\":\"7654321\",\"backgroundKey\":\"" + KEY + "\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(40313));
        for (String body : List.of("{}", "{\"backgroundKey\":\" \"}", "{\"backgroundKey\":\"" + "a".repeat(129) + "\"}")) {
            mvc.perform(change(body)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(rooms);
    }

    /** 构造带房间会话的背景修改请求。 */
    private static MockHttpServletRequestBuilder change(String body) {
        return post("/room/background/set").header(RequireRoomSession.HEADER, "sid")
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
