package com.voice.app.module.report.model.response;

/**
 * 举报原因编码及当前语言文案。
 *
 * @author scx
 */
public record ReportReasonTypeVO(
        /** 提交时使用的固定编码。 */
        String reasonType,
        /** 表单选项。 */
        String label) {
}
