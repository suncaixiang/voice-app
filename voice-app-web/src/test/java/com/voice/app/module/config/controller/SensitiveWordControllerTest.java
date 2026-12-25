package com.voice.app.module.config.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.RegularAccountInterceptor;
import com.voice.app.module.config.facade.SensitiveWordFacade;
import com.voice.app.module.room.RoomSessionInterceptor;
import com.voice.config.service.SensitiveWordService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountType;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证房外登录用户全量查询词表的响应契约。
 *
 * @author scx
 */
class SensitiveWordControllerTest {
    /** 清理测试线程绑定的登录账号。 */
    @AfterEach
    void clearLogin() {
        LoginContext.clear();
    }

    /** 正式和游客账号均可无参数读取完整词表，空词库也必须返回数组。 */
    @Test
    void listsAllWordsOutsideRoom() throws Exception {
        var words = mock(SensitiveWordService.class);
        var facade = new SensitiveWordFacade();
        ReflectionTestUtils.setField(facade, "words", words);
        var controller = new SensitiveWordController();
        ReflectionTestUtils.setField(controller, "facade", facade);
        var mvc = MockMvcBuilders.standaloneSetup(controller)
                .addInterceptors(new RegularAccountInterceptor(), new RoomSessionInterceptor()).build();
        for (var type : List.of(AccountType.GUEST, AccountType.REGULAR)) {
            var actor = new UserAccountDO();
            actor.setUserId("01234567");
            actor.setAccountType(type.name());
            LoginContext.set(actor);
            when(words.listWords()).thenReturn(List.of("示例词", "示例")).thenReturn(List.of());
            mvc.perform(post("/sensitive-words/list")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0]").value("示例词"))
                    .andExpect(jsonPath("$.data[1]").value("示例"));
            mvc.perform(post("/sensitive-words/list")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray()).andExpect(jsonPath("$.data").isEmpty());
        }
    }
}
