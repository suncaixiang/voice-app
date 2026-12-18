package com.voice.app.module.feedback.controller;

import com.voice.app.module.feedback.facade.FeedbackFacade;
import com.voice.app.module.feedback.model.request.SubmitFeedbackDTO;
import com.voice.app.module.feedback.model.response.FeedbackIssueTypeVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 问题反馈入口。未登录、已登录游客及正式用户按当前身份提交，无需进入房间。
 *
 * @author scx
 */
@Tag(name = "问题反馈")
@RestController
@RequestMapping("/feedback")
public class FeedbackController {
    /** 从登录上下文绑定当前提交人。 */
    @Resource
    private FeedbackFacade feedback;

    /** 已登录游客和正式账号提交反馈。 */
    @Operation(summary = "已登录提交问题反馈", description = "需要登录。可提交 LOGIN_REGISTRATION 以外的类型，最多 3 个 FEEDBACK 附件。")
    @PostMapping("/submit")
    public ApiResponse<Void> submit(@Valid @RequestBody SubmitFeedbackDTO request) {
        feedback.submit(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 登录与注册问题可免登录提交，携带有效凭证时记录当前账号。 */
    @Operation(summary = "提交登录与注册问题", description = "Authorization 可选。仅接受 LOGIN_REGISTRATION，最多 3 个 LOGIN_FEEDBACK 附件。")
    @PostMapping("/submit-anonymous")
    public ApiResponse<Void> submitAnonymous(@Valid @RequestBody SubmitFeedbackDTO request) {
        feedback.submitAnonymous(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 查询反馈问题类型及显示文案。 */
    @Operation(summary = "查询反馈问题类型", description = "未登录仅返回登录与注册，已登录返回其余类型。")
    @PostMapping("/issue-types")
    public ApiResponse<List<FeedbackIssueTypeVO>> issueTypes() {
        return ApiResponse.ok(feedback.issueTypes(), RequestIds.current());
    }
}
