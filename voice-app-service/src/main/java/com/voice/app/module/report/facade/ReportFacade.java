package com.voice.app.module.report.facade;

import com.voice.app.context.ClientContext;
import com.voice.app.context.LoginContext;
import com.voice.app.module.report.model.request.SubmitReportDTO;
import com.voice.app.module.report.model.response.ReportReasonTypeVO;
import com.voice.user.enums.ReportMessageType;
import com.voice.user.enums.ReportReasonType;
import com.voice.user.enums.ReportSource;
import com.voice.user.model.command.SubmitReportCommand;
import com.voice.user.service.UserReportService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * 绑定举报人及客户端语言，按消息入口读取所选消息类型。
 *
 * @author scx
 */
@Service
public class ReportFacade {
    /** Core 负责确认被举报人和取证。 */
    @Resource
    private UserReportService reports;

    /** 游客及正式账号均可查询完整的举报原因列表。 */
    public List<ReportReasonTypeVO> reasonTypes() {
        LoginContext.require();
        boolean chinese = "zh".equals(Locale.forLanguageTag(ClientContext.language()).getLanguage());
        return Arrays.stream(ReportReasonType.values())
                .map(reason -> new ReportReasonTypeVO(reason.name(), chinese ? reason.getLabel() : reason.getEnglish()))
                .toList();
    }

    /** 举报人只取登录上下文，非消息入口由服务端查询原文与作者。 */
    public void submit(SubmitReportDTO request) {
        String reporter = LoginContext.requireUserId();
        var source = ReportSource.parse(request.getSource());
        var command = request.clone(SubmitReportCommand.class);
        command.setReporterUserId(reporter);
        command.setLanguage(ClientContext.language());
        command.setSource(source);
        command.setReasonType(ReportReasonType.parse(request.getReasonType()));
        if (source == ReportSource.ROOM_MESSAGE || source == ReportSource.PRIVATE_MESSAGE) {
            command.setMessageType(ReportMessageType.parse(request.getMessageType()));
        }
        reports.submit(command);
    }
}
