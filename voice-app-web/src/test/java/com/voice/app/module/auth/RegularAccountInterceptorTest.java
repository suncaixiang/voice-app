package com.voice.app.module.auth;

import com.voice.app.context.LoginContext;
import com.voice.app.module.im.controller.ImController;
import com.voice.app.module.im.facade.ImFacade;
import com.voice.app.module.im.model.response.ImChatPermissionVO;
import com.voice.app.module.im.model.response.ImProfileVO;
import com.voice.app.module.moment.controller.MomentController;
import com.voice.app.module.room.controller.RoomController;
import com.voice.app.module.room.controller.RoomFollowController;
import com.voice.app.module.user.controller.UserRelationController;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountStatus;
import com.voice.user.enums.AccountType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通过实际路由验证正式账号限制，避免误拦同一控制器中的查询。
 *
 * @author scx
 */
class RegularAccountInterceptorTest {
    /** 检查拒绝请求时不调用凭证和私聊服务。 */
    private final ImFacade im = mock(ImFacade.class);
    /** 控制器使用正式环境的拦截器和统一异常响应。 */
    private MockMvc mvc;

    /** 默认绑定状态正常的游客，确保账号类型独立于资料状态。 */
    @BeforeEach
    void setUp() {
        ImController controller = new ImController();
        ReflectionTestUtils.setField(controller, "im", im);
        mvc = MockMvcBuilders.standaloneSetup(controller, new MomentController(), new UserRelationController(),
                        new RoomController(), new RoomFollowController())
                .addInterceptors(new RegularAccountInterceptor())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        login(AccountType.GUEST);
    }

    /** 防止线程复用时继承其他用例的登录账号。 */
    @AfterEach
    void clearLogin() {
        LoginContext.clear();
    }

    /** 绑定登录过滤器已读取的账号。 */
    private static void login(AccountType type) {
        UserAccountDO actor = new UserAccountDO();
        actor.setAccountType(type.name());
        actor.setStatus(AccountStatus.NORMAL.name());
        LoginContext.set(actor);
    }

    /** 游客在解析发布内容和操作对象之前就收到统一的账号限制。 */
    @ParameterizedTest
    @ValueSource(strings = {"/moments", "/moments/1/like", "/moments/1/unlike", "/moments/1/comments/create",
            "/user/follow", "/user/unfollow", "/user/remove-follower", "/room/create", "/room/follow", "/room/unfollow"})
    void guestCannotInteract(String path) throws Exception {
        mvc.perform(post(path)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(40316));
    }

    /** 游客不签发聊天凭证，也不能申请私聊。 */
    @ParameterizedTest
    @ValueSource(strings = {"/im/credential", "/im/chat-permission"})
    void guestCannotStartChat(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(40316));
        verifyNoInteractions(im);
    }

    /** 查询聊天资料时不限制调用方的账号类型，请求用户号原样传给资料服务。 */
    @Test
    void guestCanQueryProfiles() throws Exception {
        when(im.profiles(List.of("12345678"))).thenReturn(List.of(
                new ImProfileVO("12345678", "u12345678", "Guest", "", true, false)));
        mvc.perform(get("/im/profiles").param("userIds", "12345678")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").value("12345678"));
    }

    /** 正式账号继续由业务服务判定对方是否可私聊。 */
    @Test
    void regularAccountCanRequestPermission() throws Exception {
        login(AccountType.REGULAR);
        when(im.chatPermission("12345678")).thenReturn(new ImChatPermissionVO(true));
        mvc.perform(get("/im/chat-permission").param("targetUserId", "12345678")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.allowed").value(true));
    }
}
