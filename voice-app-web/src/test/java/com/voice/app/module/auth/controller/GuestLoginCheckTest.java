package com.voice.app.module.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.voice.app.filter.ClientHeaderFilter;
import com.voice.app.filter.LoginFilter;
import com.voice.app.module.auth.facade.AuthFacade;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.config.VoiceProperties;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dto.ClientStamp;
import com.voice.user.model.command.LoginCommand;
import com.voice.user.service.LoginService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通过实际请求头、登录过滤器及登录入口验证三方登录记录查询。
 *
 * @author scx
 */
class GuestLoginCheckTest {
    /** 只替换 Core 登录服务，保留真实请求及设备绑定。 */
    private final LoginService logins = mock(LoginService.class);
    /** 无登录身份的 App 登录页。 */
    private MockMvc mvc;

    /** 模拟登录页通过设备请求头和登录过滤器查询记录。 */
    @BeforeEach
    void setup() {
        var controller = new AuthController();
        var auth = new AuthFacade();
        setField(auth, "logins", logins);
        setField(controller, "auth", auth);
        setField(controller, "properties", new VoiceProperties());
        var headers = new ClientHeaderFilter();
        var login = new LoginFilter();
        setField(headers, "json", new ObjectMapper());
        setField(login, "json", new ObjectMapper());
        mvc = MockMvcBuilders.standaloneSetup(controller).addFilters(headers, login)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    /** 无需令牌，设备号仅取请求头，不允许请求体替换。 */
    @Test
    void checksHeaderDeviceBeforeLogin() throws Exception {
        when(logins.hasThirdPartyLogin("new")).thenReturn(false);
        when(logins.hasThirdPartyLogin("used")).thenReturn(true);
        mvc.perform(request("/auth/guest/check").header("X-Device-Id", " new ").content("{}"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.code").value(0)).andExpect(jsonPath("$.data.hasThirdPartyLogin").value(false));
        mvc.perform(request("/auth/guest/check").header("X-Device-Id", "used").content("{\"deviceId\":\"new\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.hasThirdPartyLogin").value(true))
                .andExpect(jsonPath("$.data.userId").doesNotExist()).andExpect(jsonPath("$.data.method").doesNotExist());
    }

    /** 登录使用当次请求头，伪造的请求体字段不影响设备信息，超长语言保留完整子标签。 */
    @Test
    void loginUsesCurrentDeviceHeaders() throws Exception {
        // 模拟平台拒绝授权，验证传到 Core 的信息，无需构造登录成功后的个人主页数据。
        when(logins.login(any(), any(), any())).thenThrow(new BizException(ErrorCode.AUTH_FAILED));
        mvc.perform(post("/auth/login").contentType("application/json")
                        .header("X-Device-Id", " current ").header("X-App-Version", "1.0")
                        .header("X-Platform", "ios").header("X-Device-Model", "iPhone 15").header("X-OS-Version", "18.2")
                        .header("Accept-Language", "en-US-abcdefgh-abcdefgh-abcdefgh-extra")
                        .content("""
                                {"method":"GOOGLE","identityToken":"proof","deviceId":"other"}
                                """))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(40101));
        verify(logins).login(new LoginCommand("GOOGLE", "proof"),
                new ClientStamp("current", "1.0", "IOS", "en-US-abcdefgh-abcdefgh-abcdefgh", "iPhone 15", "18.2"),
                "127.0.0.1");
    }

    /** 缺少设备号或设备号超过公共上限，不能被视为新设备。 */
    @Test
    void invalidDeviceNeverReachesService() throws Exception {
        mvc.perform(request("/auth/guest/check").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        mvc.perform(request("/auth/guest/check").header("X-Device-Id", "x".repeat(129)).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        verifyNoInteractions(logins);
    }

    /** 公共请求头中保留设备号供各测试单独设置。 */
    private static MockHttpServletRequestBuilder request(String path) {
        return post(path).contentType("application/json").header("X-App-Version", "1.0")
                .header("X-Platform", "IOS").header("Accept-Language", "en");
    }
}
