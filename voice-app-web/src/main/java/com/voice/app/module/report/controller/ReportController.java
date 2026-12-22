package com.voice.app.module.report.controller;

import com.voice.app.module.report.facade.ReportFacade;
import com.voice.app.module.report.model.request.SubmitReportDTO;
import com.voice.app.module.report.model.response.ReportReasonTypeVO;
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
 * 登录用户的举报入口，游客无需开通私信服务。
 *
 * @author scx
 */
@Tag(name = "举报")
@RestController
@RequestMapping("/report")
public class ReportController {
    /** 绑定登录身份和举报表单。 */
    @Resource
    private ReportFacade reports;

    /** 所有对象共用一组原因。 */
    @Operation(summary = "查询举报原因", description = "需要登录，按 Accept-Language 返回文案。")
    @PostMapping("/reason-types")
    public ApiResponse<List<ReportReasonTypeVO>> reasonTypes() {
        return ApiResponse.ok(reports.reasonTypes(), RequestIds.current());
    }

    /** 成功只表示已收到举报。 */
    @Operation(summary = "提交举报", description = "需要登录。消息提交原文或原图对象键。证据使用 REPORT 上传，最多3个，免审核。")
    @PostMapping("/submit")
    public ApiResponse<Void> submit(@Valid @RequestBody SubmitReportDTO request) {
        reports.submit(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
