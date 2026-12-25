package com.voice.app.module.feedback.controller;

import com.voice.app.context.LoginContext;
import com.voice.app.filter.ClientHeaderFilter;
import com.voice.app.module.feedback.facade.FeedbackFacade;
import com.voice.app.module.room.RoomSessionInterceptor;
import com.voice.infrastructure.web.GlobalExceptionHandler;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountType;
import com.voice.user.model.command.SubmitFeedbackCommand;
import com.voice.user.service.UserFeedbackService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 校验问题反馈的登录要求、对象键和提交参数。
 *
 * @author scx
 */
class FeedbackControllerTest {
    /** 只隔离存储与数据库，保留真实登录上下文和请求转换。 */
    private final UserFeedbackService feedback = mock(UserFeedbackService.class);
    /** 通过现有拦截器检查房间外访问。 */
    private MockMvc mvc;

    /** 使用尚未升级的游客账号。 */
    @BeforeEach
    void setup() {
        var facade = new FeedbackFacade();
        ReflectionTestUtils.setField(facade, "feedback", feedback);
        var controller = new FeedbackController();
        ReflectionTestUtils.setField(controller, "feedback", facade);
        var filter = new ClientHeaderFilter();
        ReflectionTestUtils.setField(filter, "json", new com.fasterxml.jackson.databind.ObjectMapper());
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .addFilters(filter)
                .defaultRequest(post("/").header("X-Device-Id", "device-A").header("X-App-Version", "1.0.0")
                        .header("X-Platform", "IOS").header("Accept-Language", "en"))
                .addInterceptors(new RoomSessionInterceptor()).setControllerAdvice(new GlobalExceptionHandler()).build();
        var account = new UserAccountDO();
        account.setUserId("01234567");
        account.setAccountType(AccountType.GUEST.name());
        LoginContext.set(account);
    }

    /** 避免测试之间残留登录身份。 */
    @AfterEach
    void clear() {
        LoginContext.clear();
    }

    /** 免登录反馈未上报机型和系统版本时照常提交，不能从请求体补入这两个字段。 */
    @Test
    void acceptsMissingDeviceInformation() throws Exception {
        LoginContext.clear();
        mvc.perform(post("/feedback/submit-anonymous").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"LOGIN_REGISTRATION","description":"登录失败","deviceModel":"fake","osVersion":"0"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        var saved = ArgumentCaptor.forClass(SubmitFeedbackCommand.class);
        verify(feedback).submit(saved.capture());
        assertNull(saved.getValue().getDeviceModel());
        assertNull(saved.getValue().getOsVersion());
        assertEquals("1.0.0", saved.getValue().getAppVersion());
    }

    /** 客户端额外传入表单字段不能覆盖当前游客身份和请求头中的设备信息。 */
    @Test
    void guestSubmitsWithoutRoom() throws Exception {
        mvc.perform(post("/feedback/submit")
                .header("X-Device-Model", "iPhone 15 Pro").header("X-OS-Version", "18.2.1")
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"CHAT","description":"聊天异常","whatsapp":"0012","userId":"12345678",
                 "appVersion":"0","platform":"ANDROID","osVersion":"0","deviceModel":"fake","language":"ar",
                 "objectKeys":["feedback/20261217/bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.mov",
                               "feedback/20261217/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.png"]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        var captor = ArgumentCaptor.forClass(SubmitFeedbackCommand.class);
        verify(feedback).submit(captor.capture());
        var command = captor.getValue();
        assertEquals("01234567", command.getUserId());
        assertEquals("CHAT", command.getIssueType());
        assertEquals("聊天异常", command.getDescription());
        assertEquals("0012", command.getWhatsapp());
        assertEquals("1.0.0", command.getAppVersion());
        assertEquals("IOS", command.getPlatform());
        assertEquals("iPhone 15 Pro", command.getDeviceModel());
        assertEquals("18.2.1", command.getOsVersion());
        assertEquals("en", command.getLanguage());
        assertEquals(List.of("feedback/20261217/" + "b".repeat(32) + ".mov",
                "feedback/20261217/" + "a".repeat(32) + ".png"), command.getObjectKeys());
    }

    /** 不允许反序列化时静默丢弃旧客户端的附件编号，必须交由 Core 拒绝非法对象键。 */
    @Test
    void legacyNumbersAreNotSilentlyDropped() throws Exception {
        mvc.perform(post("/feedback/submit").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"CHAT","description":"聊天异常","attachmentNos":["aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"]}
                """)).andExpect(status().isOk());
        var captor = ArgumentCaptor.forClass(SubmitFeedbackCommand.class);
        verify(feedback).submit(captor.capture());
        assertEquals(List.of("a".repeat(32)), captor.getValue().getObjectKeys());
    }

    /** 必填字段、纯数字和附件总数在接口层先行校验。 */
    @Test
    void invalidFormDoesNotSubmit() throws Exception {
        for (String body : List.of("{}", "{\"issueType\":\"CHAT\",\"description\":\" \"}",
                "{\"issueType\":\"CHAT\",\"description\":\"x\",\"whatsapp\":\"+1\"}",
                "{\"issueType\":\"CHAT\",\"description\":\"x\",\"objectKeys\":[\"a\",\"b\",\"c\",\"d\"]}")) {
            mvc.perform(post("/feedback/submit").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        }
        verifyNoInteractions(feedback);
    }

    /** 未登录保留附件顺序，不接受表单中伪造的用户号。 */
    @Test
    void anonymousLoginFeedback() throws Exception {
        LoginContext.clear();
        mvc.perform(post("/feedback/submit-anonymous")
                .header("X-App-Version", "2.0.4").header("X-Platform", "android")
                .header("X-Device-Model", "SM-S928B").header("X-OS-Version", "15")
                .header("Accept-Language", "zh-CN").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"LOGIN_REGISTRATION","description":"无法登录","userId":"12345678",
                 "objectKeys":["feedback/login/20261217/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.png"]}
                """)).andExpect(status().isOk());
        var saved = ArgumentCaptor.forClass(SubmitFeedbackCommand.class);
        verify(feedback).submit(saved.capture());
        assertNull(saved.getValue().getUserId());
        assertEquals("2.0.4", saved.getValue().getAppVersion());
        assertEquals("ANDROID", saved.getValue().getPlatform());
        assertEquals("SM-S928B", saved.getValue().getDeviceModel());
        assertEquals("15", saved.getValue().getOsVersion());
        assertEquals("zh-CN", saved.getValue().getLanguage());
        assertEquals(List.of("feedback/login/20261217/" + "a".repeat(32) + ".png"), saved.getValue().getObjectKeys());
        assertEquals("LOGIN_REGISTRATION", saved.getValue().getIssueType());
    }

    /** 语言标签超过反馈列宽时保留完整子标签，不因此拒绝反馈。 */
    @Test
    void keepsCompleteLanguageSubtags() throws Exception {
        mvc.perform(post("/feedback/submit")
                .header("Accept-Language", "en-US-x-abcdefgh-ijklmnop-qrstuvwx-yz")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"issueType\":\"CHAT\",\"description\":\"反馈\"}"))
                .andExpect(status().isOk());
        var saved = ArgumentCaptor.forClass(SubmitFeedbackCommand.class);
        verify(feedback).submit(saved.capture());
        assertEquals("en-US-x-abcdefgh-ijklmnop", saved.getValue().getLanguage());
    }

    /** 登录问题必须走免登录入口，不能从普通提交降级为匿名反馈。 */
    @Test
    void anonymousCannotUseAuthenticatedEndpoint() throws Exception {
        LoginContext.clear();
        mvc.perform(post("/feedback/submit").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"LOGIN_REGISTRATION","description":"无法登录"}
                """)).andExpect(status().isUnauthorized());
        verifyNoInteractions(feedback);
    }

    /** 免登录接口允许已登录用户提交登录问题，用户号仍取自认证上下文。 */
    @Test
    void loggedInCanSubmitLoginIssueWithAttachments() throws Exception {
        mvc.perform(post("/feedback/submit-anonymous").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"LOGIN_REGISTRATION","description":"登录异常","userId":"12345678",
                 "objectKeys":["feedback/login/20261217/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.png"]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        var saved = ArgumentCaptor.forClass(SubmitFeedbackCommand.class);
        verify(feedback).submit(saved.capture());
        assertEquals("01234567", saved.getValue().getUserId());
        assertEquals("LOGIN_REGISTRATION", saved.getValue().getIssueType());
        assertEquals(List.of("feedback/login/20261217/" + "a".repeat(32) + ".png"), saved.getValue().getObjectKeys());
    }

    /** 即使携带有效凭证，其他问题也必须走普通反馈入口。 */
    @Test
    void loginIssueEndpointRejectsChatWhenLoggedIn() throws Exception {
        mvc.perform(post("/feedback/submit-anonymous").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"CHAT","description":"聊天异常"}
                """)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        verifyNoInteractions(feedback);
    }

    /** 免登录入口同样校验描述及联系方式，不允许跳过表单校验。 */
    @Test
    void invalidAnonymousFormDoesNotSubmit() throws Exception {
        LoginContext.clear();
        mvc.perform(post("/feedback/submit-anonymous").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"LOGIN_REGISTRATION","description":"无法登录","whatsapp":"+12"}
                """)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40000));
        verifyNoInteractions(feedback);
    }

    /** 普通反馈接口不接收登录问题。 */
    @Test
    void loggedInCannotSubmitLoginFeedback() throws Exception {
        mvc.perform(post("/feedback/submit").contentType(MediaType.APPLICATION_JSON).content("""
                {"issueType":"LOGIN_REGISTRATION","description":"无法登录"}
                """)).andExpect(status().isBadRequest());
        verifyNoInteractions(feedback);
    }

    /** 未登录不能反馈聊天问题。 */
    @Test
    void anonymousCannotSubmitChat() throws Exception {
        LoginContext.clear();
        mvc.perform(post("/feedback/submit-anonymous").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"issueType\":\"CHAT\",\"description\":\"x\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(40102));
        verifyNoInteractions(feedback);
    }

    /** 校验问题类型顺序和显示文案。 */
    @Test
    void listsIssueTypes() throws Exception {
        mvc.perform(post("/feedback/issue-types")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(7))
                .andExpect(jsonPath("$.data[0].issueType").value("VOICE_ROOM"))
                .andExpect(jsonPath("$.data[0].label").value("Voice Room"));
        LoginContext.clear();
        mvc.perform(post("/feedback/issue-types")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].issueType").value("LOGIN_REGISTRATION"));
    }
}
