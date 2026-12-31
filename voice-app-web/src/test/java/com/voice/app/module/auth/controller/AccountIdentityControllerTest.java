package com.voice.app.module.auth.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.RegularAccountInterceptor;
import com.voice.app.module.auth.facade.AccountIdentityFacade;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountType;
import com.voice.user.enums.LoginMethod;
import com.voice.user.model.IdentityBinding;
import com.voice.user.service.AccountIdentityService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通过真实路由、正式账号拦截器和 Facade 验证本人绑定、权限及展示契约。
 *
 * @author scx
 */
class AccountIdentityControllerTest {
    /** 仅隔离 Core，保留请求转换和异常处理。 */
    private final AccountIdentityService identities = mock(AccountIdentityService.class);
    /** 模拟登录过滤器设置的当前账号。 */
    private final UserAccountDO user = new UserAccountDO();
    /** 客户端请求入口。 */
    private MockMvc mvc;

    /** 正式账号来自认证上下文，不能信任请求体中额外提供的身份字段。 */
    @BeforeEach
    void setup() {
        user.setAccountType(AccountType.REGULAR.name());
        user.setUserId("10000001");
        LoginContext.set(user, "current");
        var facade = new AccountIdentityFacade();
        var controller = new AccountIdentityController();
        setField(facade, "identities", identities);
        setField(controller, "identities", facade);
        mvc = MockMvcBuilders.standaloneSetup(controller).addInterceptors(new RegularAccountInterceptor())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    /** 防止下一个请求继承登录上下文。 */
    @AfterEach
    void clear() {
        LoginContext.clear();
    }

    /** 绑定状态只公开平台及操作权限。 */
    @Test
    void listReturnsOnlyVisibleFields() throws Exception {
        when(identities.list("10000001")).thenReturn(List.of(new IdentityBinding(LoginMethod.GOOGLE, true, false),
                new IdentityBinding(LoginMethod.FACEBOOK, false, false), new IdentityBinding(LoginMethod.APPLE, false, false)));
        mvc.perform(post("/auth/identity/list").contentType("application/json").content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].method").value("GOOGLE"))
                .andExpect(jsonPath("$.data[0].bound").value(true))
                .andExpect(jsonPath("$.data[0].canUnbind").value(false))
                .andExpect(jsonPath("$.data[1].method").value("FACEBOOK"))
                .andExpect(jsonPath("$.data[2].method").value("APPLE"))
                .andExpect(jsonPath("$.data[0].providerSubject").doesNotExist())
                .andExpect(jsonPath("$.data[0].email").doesNotExist())
                .andExpect(jsonPath("$.data[0].id").doesNotExist());
    }

    /** 写入不换发令牌，也不回查状态。 */
    @Test
    void writesUseAuthenticatedAccountAndSession() throws Exception {
        mvc.perform(post("/auth/identity/bind").contentType("application/json").content("""
                {"method":"APPLE","identityToken":"proof","userId":"10000002","sessionId":"other","providerSubject":"fake"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(identities).bind("10000001", "current", LoginMethod.APPLE, "proof");
        mvc.perform(post("/auth/identity/unbind").contentType("application/json").content("""
                {"method":"GOOGLE","userId":"10000002"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(identities).unbind("10000001", "current", LoginMethod.GOOGLE);
        verifyNoMoreInteractions(identities);
    }

    /** 游客即使已登录也不能进入账号绑定管理。 */
    @ParameterizedTest
    @ValueSource(strings = {"list", "bind", "unbind"})
    void guestCannotManageIdentities(String action) throws Exception {
        user.setAccountType(AccountType.GUEST.name());
        mvc.perform(post("/auth/identity/" + action).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(40316));
        verifyNoInteractions(identities);
    }

    /** 未提供凭证或平台错误时不调用第三方验证。 */
    @Test
    void rejectsInvalidRequest() throws Exception {
        mvc.perform(post("/auth/identity/bind").contentType("application/json").content("{\"method\":\"APPLE\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        mvc.perform(post("/auth/identity/unbind").contentType("application/json").content("{\"method\":\"OTHER\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        verifyNoInteractions(identities);
    }

    /** 即使客户端仍显示解绑按钮，最后一个平台也必须返回冲突，不能包装成成功。 */
    @Test
    void lastIdentityReturnsConflict() throws Exception {
        doThrow(new BizException(ErrorCode.IDENTITY_LAST_REQUIRED)).when(identities)
                .unbind("10000001", "current", LoginMethod.APPLE);
        mvc.perform(post("/auth/identity/unbind").contentType("application/json").content("""
                {"method":"APPLE","canUnbind":true,"userId":"10000002"}
                """)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(40909))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    /** 第三方被占用时只返回业务错误，不能切换用户。 */
    @Test
    void occupiedIdentityReturnsConflict() throws Exception {
        doThrow(new BizException(ErrorCode.IDENTITY_IN_USE)).when(identities)
                .bind("10000001", "current", LoginMethod.FACEBOOK, "proof");
        mvc.perform(post("/auth/identity/bind").contentType("application/json").content("""
                {"method":"FACEBOOK","identityToken":"proof"}
                """)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(40908))
                .andExpect(jsonPath("$.data").doesNotExist());
    }
}
