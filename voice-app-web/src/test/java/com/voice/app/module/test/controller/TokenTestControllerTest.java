package com.voice.app.module.test.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.module.test.facade.TokenTestFacade;
import com.voice.app.module.test.model.request.UpdateTokenExpireDTO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.config.VoiceProperties;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.manager.LoginSessions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证测试接口的环境隔离、操作权限和请求契约。
 *
 * @author scx
 */
class TokenTestControllerTest {
    /** 会话读取仅在操作人通过权限校验后发生。 */
    private final RedissonClient redis = mock(RedissonClient.class);
    /** 真实装配两个组件，避免只验证注解文本。 */
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withBean(RedissonClient.class, () -> redis)
            .withBean(VoiceProperties.class, VoiceProperties::new)
            .withUserConfiguration(LoginSessions.class, TokenTestController.class, TokenTestFacade.class);

    /** 模拟登录过滤器清理当前线程。 */
    @AfterEach
    void clear() {
        LoginContext.clear();
    }

    /** 默认环境及包含生产配置的任何组合均不暴露入口。 */
    @ParameterizedTest
    @ValueSource(strings = {"default", "prod", "prod,test", "local,prod"})
    void productionDoesNotLoadTestComponents(String profiles) {
        runner.withPropertyValues("spring.profiles.active=" + profiles).run(context ->
                assertThat(context).doesNotHaveBean(TokenTestController.class).doesNotHaveBean(TokenTestFacade.class));
    }

    /** 只校验登录人的权限，不能冒用请求体中的授权用户号。 */
    @ParameterizedTest
    @ValueSource(strings = {"local", "test"})
    void onlyConfiguredOperatorsMaySelectAnotherAccount(String profile) {
        runner.withPropertyValues("spring.profiles.active=" + profile, "voice.test.token.operators=12345678,01234567")
                .run(context -> {
                    var controller = context.getBean(TokenTestController.class);
                    var dto = new UpdateTokenExpireDTO("12345678", 30);
                    var user = new UserAccountDO();
                    user.setUserId("87654321");
                    LoginContext.set(user, "sid");
                    assertEquals(ErrorCode.FORBIDDEN, assertThrows(BizException.class, () -> controller.update(dto)).errorCode());
                    verifyNoInteractions(redis);
                    // 白名单中的第二个用户可以查询目标登录，目标未登录时沿用未找到错误。
                    user.setUserId("01234567");
                    RBucket<String> index = mock(RBucket.class);
                    when(redis.<String>getBucket("auth:app:user:12345678")).thenReturn(index);
                    assertEquals(ErrorCode.NOT_FOUND, assertThrows(BizException.class, () -> controller.update(dto)).errorCode());
                });
    }

    /** 测试环境未配置操作人时，已登录的用户也没有调整权限。 */
    @Test
    void emptyOperatorListDeniesAccess() {
        runner.withPropertyValues("spring.profiles.active=test", "voice.test.token.operators=").run(context -> {
            var user = new UserAccountDO();
            user.setUserId("01234567");
            LoginContext.set(user, "sid");
            var request = new UpdateTokenExpireDTO(user.getUserId(), 10);
            var facade = context.getBean(TokenTestFacade.class);
            assertEquals(ErrorCode.FORBIDDEN, assertThrows(BizException.class, () -> facade.update(request)).errorCode());
            verifyNoInteractions(redis);
        });
    }

    /** 校验目标用户号和秒数，调用成功只返回成功标识。 */
    @Test
    void validatesAndForwardsRequest() throws Exception {
        var facade = mock(TokenTestFacade.class);
        var controller = new TokenTestController();
        ReflectionTestUtils.setField(controller, "tokens", facade);
        var mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
        for (String body : List.of("{}", "{\"userId\":\"1234567x\",\"expireSeconds\":1}",
                "{\"userId\":\"01234567\"}", "{\"userId\":\"01234567\",\"expireSeconds\":0}")) {
            mvc.perform(post("/test/token/update").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(facade);
        mvc.perform(post("/test/token/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"01234567\",\"expireSeconds\":30}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(facade).update(new UpdateTokenExpireDTO("01234567", 30));
    }
}
