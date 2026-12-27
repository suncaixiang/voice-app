package com.voice.app.module.auth.controller;

import com.voice.app.context.ClientContext;
import com.voice.app.context.ClientHeaders;
import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.RegularAccountInterceptor;
import com.voice.app.module.auth.facade.GuestUpgradeFacade;
import com.voice.app.module.auth.model.request.GuestUpgradeDTO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.config.VoiceProperties;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.room.service.RoomSessionService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.dto.ClientStamp;
import com.voice.user.enums.AccountType;
import com.voice.user.enums.LoginMethod;
import com.voice.user.model.command.GuestUpgradeCommand;
import com.voice.user.service.GuestUpgradeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证游客转正的请求身份、房间清理、返回值与错误码。
 *
 * @author scx
 */
class GuestUpgradeControllerTest {
    /** 常规授权请求。 */
    private static final String BODY = """
            {"method":"APPLE","identityToken":"proof"}
            """;
    /** 隔离账号库和外部平台。 */
    private final GuestUpgradeService upgrades = mock(GuestUpgradeService.class);
    /** 观察退房时使用的用户号和登录编号。 */
    private final RoomSessionService rooms = mock(RoomSessionService.class);
    /** 模拟鉴权后得到的游客。 */
    private final UserAccountDO user = new UserAccountDO();
    /** 通过真实路由及校验器执行请求。 */
    private MockMvc mvc;

    /** 游客能通过正式账号拦截器进入转正入口。 */
    @BeforeEach
    void setup() {
        user.setAccountType(AccountType.GUEST.name());
        user.setUserId("10000001");
        LoginContext.set(user, "active");
        ClientContext.set(new ClientHeaders.Value("device", "1.0", "IOS", "en", "iPhone 15", "18.2"));
        var facade = new GuestUpgradeFacade();
        var controller = new GuestUpgradeController();
        setField(facade, "upgrades", upgrades);
        setField(facade, "rooms", rooms);
        setField(controller, "guests", facade);
        setField(controller, "properties", new VoiceProperties());
        mvc = MockMvcBuilders.standaloneSetup(controller).addInterceptors(new RegularAccountInterceptor())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    /** 清除同一工作线程上的身份和设备。 */
    @AfterEach
    void clear() {
        LoginContext.clear();
        ClientContext.clear();
    }

    /** 只信任服务端解析的身份和请求来源，不要求房间参数，成功不换发登录凭证。 */
    @Test
    void upgradesOnlyCurrentGuest() throws Exception {
        doAnswer(call -> {
            GuestUpgradeCommand request = call.getArgument(0);
            assertEquals(new GuestUpgradeCommand("10000001", "active", LoginMethod.GOOGLE,
                    "proof", new ClientStamp("device", "1.0", "IOS", "en", "iPhone 15", "18.2"), "127.0.0.1"), request);
            BiConsumer<String, String> leave = call.getArgument(1);
            leave.accept(request.userId(), request.loginSessionId());
            return null;
        }).when(upgrades).upgrade(any(), any());
        mvc.perform(post("/auth/upgrade").contentType("application/json").content("""
                {"method":"GOOGLE","identityToken":"proof","userId":"10000002","loginSessionId":"fake",
                 "deviceId":"other","ip":"other","roomNo":"1234567"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(rooms).leaveByLoginSession("10000001", "active");
        verifyNoMoreInteractions(rooms);
        assertFalse(new GuestUpgradeDTO("GOOGLE", "proof").toString().contains("proof"));
    }

    /** 非法请求或正式账号都不能触发退房。 */
    @Test
    void invalidRequestsDoNotUpgrade() throws Exception {
        mvc.perform(post("/auth/upgrade").contentType("application/json").content("{\"method\":\"GOOGLE\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        mvc.perform(post("/auth/upgrade").contentType("application/json")
                        .content("{\"method\":\"UNKNOWN\",\"identityToken\":\"proof\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        user.setAccountType(AccountType.REGULAR.name());
        mvc.perform(post("/auth/upgrade").contentType("application/json").content(BODY))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(40900));
        verifyNoInteractions(rooms, upgrades);
    }

    /** 占用时不切换账号，退房失败时不能返回成功。 */
    @Test
    void preservesBusinessErrors() throws Exception {
        doThrow(new BizException(ErrorCode.IDENTITY_IN_USE), new BizException(ErrorCode.ROOM_UNAVAILABLE))
                .when(upgrades).upgrade(any(), any());
        mvc.perform(post("/auth/upgrade").contentType("application/json").content(BODY))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(40908));
        mvc.perform(post("/auth/upgrade").contentType("application/json").content(BODY))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value(50304));
        verifyNoInteractions(rooms);
    }
}
