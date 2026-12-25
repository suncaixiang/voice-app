package com.voice.app.module.report.controller;

import com.voice.app.context.ClientContext;
import com.voice.app.context.ClientHeaders;
import com.voice.app.context.LoginContext;
import com.voice.app.module.report.facade.ReportFacade;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountType;
import com.voice.user.enums.ReportMessageType;
import com.voice.user.enums.ReportReasonType;
import com.voice.user.enums.ReportSource;
import com.voice.user.model.command.SubmitReportCommand;
import com.voice.user.service.UserReportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证举报人身份、消息转换、游客权限及原因文案。
 *
 * @author scx
 */
class ReportControllerTest {
    /** 仅替换业务存储边界。 */
    private final UserReportService reports = mock(UserReportService.class);
    /** 真实请求转换和参数校验。 */
    private MockMvc mvc;

    /** 模拟已登录的游客和中文请求头。 */
    @BeforeEach
    void setup() {
        var facade = new ReportFacade();
        ReflectionTestUtils.setField(facade, "reports", reports);
        var controller = new ReportController();
        ReflectionTestUtils.setField(controller, "reports", facade);
        mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
        var account = new UserAccountDO();
        account.setUserId("01234567");
        account.setAccountType(AccountType.GUEST.name());
        LoginContext.set(account);
        ClientContext.set(new ClientHeaders.Value("device", "1", "IOS", "zh-CN", "iPhone 15 Pro", "18.2.1"));
    }

    /** 避免请求上下文污染其他测试。 */
    @AfterEach
    void clear() {
        ClientContext.clear();
        LoginContext.clear();
    }

    /** 受理时不能伪造举报人，消息正文保持原样。 */
    @Test
    void guestReportsOneMessageWithoutMessageId() throws Exception {
        mvc.perform(post("/report/submit").contentType(MediaType.APPLICATION_JSON).content("""
                {"source":"ROOM_MESSAGE","reasonType":"SPAM","messageType":"TEXT","messageContent":" text ",
                 "targetUserId":"12345678","reporterUserId":"88888888","roomNo":"0123456","details":"说明"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isEmpty());
        var captured = ArgumentCaptor.forClass(SubmitReportCommand.class);
        verify(reports).submit(captured.capture());
        var command = captured.getValue();
        assertEquals("01234567", command.getReporterUserId());
        assertEquals("12345678", command.getTargetUserId());
        assertEquals("0123456", command.getRoomNo());
        assertEquals(" text ", command.getMessageContent());
        assertEquals("说明", command.getDetails());
        assertEquals("zh-CN", command.getLanguage());
        assertEquals(ReportSource.ROOM_MESSAGE, command.getSource());
        assertEquals(ReportReasonType.SPAM, command.getReasonType());
        assertEquals(ReportMessageType.TEXT, command.getMessageType());
    }

    /** 语言只影响文案，不改变统一编码。 */
    @Test
    void localizedReasons() throws Exception {
        mvc.perform(post("/report/reason-types")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(10))
                .andExpect(jsonPath("$.data[9].label").value("其他"));
        ClientContext.set(new ClientHeaders.Value("device", "1", "IOS", "en", "iPhone 15 Pro", "18.2.1"));
        mvc.perform(post("/report/reason-types")).andExpect(jsonPath("$.data[9].reasonType").value("OTHER"))
                .andExpect(jsonPath("$.data[9].label").value("Other"));
    }

    /** 非法原因、来源及匿名请求都不能进入写入层。 */
    @Test
    void rejectsUnknownCodesAndAnonymousRequests() throws Exception {
        var path = "/report/submit";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"USER_PROFILE\",\"reasonType\":\"BAD\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"UNKNOWN\",\"reasonType\":\"SPAM\"}"))
                .andExpect(status().isBadRequest());
        LoginContext.clear();
        mvc.perform(post("/report/reason-types")).andExpect(status().isUnauthorized());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"USER_PROFILE\",\"reasonType\":\"SPAM\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(reports);
    }
}
