package com.voice.app.module.feedback.facade;

import com.voice.app.context.ClientContext;
import com.voice.app.context.LoginContext;
import com.voice.app.module.feedback.model.request.SubmitFeedbackDTO;
import com.voice.app.module.feedback.model.response.FeedbackIssueTypeVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.user.enums.FeedbackIssueType;
import com.voice.user.model.command.SubmitFeedbackCommand;
import com.voice.user.service.UserFeedbackService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 绑定反馈提交人的登录身份，按提交顺序传递媒体对象键。
 *
 * @author scx
 */
@Service
public class FeedbackFacade {
    /** 反馈业务与附件校验。 */
    @Resource
    private UserFeedbackService feedback;

    /** 普通反馈必须登录，登录与注册问题走单独的入口。 */
    public void submit(SubmitFeedbackDTO request) {
        String userId = LoginContext.requireUserId();
        String type = FeedbackIssueType.forSubmission(request.getIssueType(), userId);
        // 普通反馈只接收与 FEEDBACK 附件场景对应的问题。
        if (FeedbackIssueType.LOGIN_REGISTRATION.name().equals(type)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "问题类型与反馈接口不匹配");
        }
        submit(request, userId, type);
    }

    /** 免登录入口仅接收登录与注册问题，有凭证时保留当前账号。 */
    public void submitAnonymous(SubmitFeedbackDTO request) {
        String userId = LoginContext.currentUserId();
        String type = FeedbackIssueType.forSubmission(request.getIssueType(), userId);
        // 携带凭证不改变该入口允许提交的问题类型。
        if (!FeedbackIssueType.LOGIN_REGISTRATION.name().equals(type)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "问题类型与反馈接口不匹配");
        }
        submit(request, userId, type);
    }

    /** 组装反馈命令并提交，身份和问题类型由调用入口确定。 */
    private void submit(SubmitFeedbackDTO request, String userId, String type) {
        SubmitFeedbackCommand command = request.clone(SubmitFeedbackCommand.class);
        // 覆盖表单值，只使用服务端确认的用户号和规范化后的类型。
        command.setUserId(userId);
        command.setIssueType(type);
        // 使用提交当次的客户端环境，登录前的反馈也能保留排查信息。
        command.setAppVersion(ClientContext.appVersion());
        command.setPlatform(ClientContext.platform());
        command.setDeviceModel(ClientContext.deviceModel());
        command.setOsVersion(ClientContext.osVersion());
        // 语言标签可包含多个子标签，超出列宽时仅保留完整的前缀，不影响原有请求头规则。
        String language = ClientContext.language();
        command.setLanguage(language.length() <= 32 ? language : language.substring(0, language.lastIndexOf('-', 32)));
        feedback.submit(command);
    }

    /** 按本次登录状态返回可提交的选项，运营后台仍可筛选全部类型。 */
    public List<FeedbackIssueTypeVO> issueTypes() {
        boolean loggedIn = LoginContext.currentUserId() != null;
        return Arrays.stream(FeedbackIssueType.values())
                .filter(type -> type.availableFor(loggedIn))
                .map(type -> new FeedbackIssueTypeVO(type.name(), type.getAppLabel()))
                .toList();
    }
}
