package com.voice.app.module.feedback.model.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.voice.common.bean.AbstractObject;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 问题反馈提交参数。账号身份由登录上下文提供。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
@ToString(onlyExplicitlyIncluded = true)
@Schema(description = "提交问题反馈")
public class SubmitFeedbackDTO extends AbstractObject {
    /** 问题类型，必填。 */
    @NotBlank
    @Schema(description = "问题类型", allowableValues = {"LOGIN_REGISTRATION", "VOICE_ROOM", "CHAT", "RECHARGE", "SECURITY", "USER_EXPERIENCE", "LAG_CRASH", "SUGGESTIONS"})
    private String issueType;
    /** 问题描述，去掉首尾空白后最多 200 个可见字符。 */
    @NotBlank
    @Schema(description = "问题描述，最多 200 个字符")
    private String description;
    /** 选填，只允许数字，保留前导零。 */
    @Pattern(regexp = "[0-9]*", message = "只能包含数字")
    @Schema(description = "WhatsApp 号码，选填，只允许数字", example = "0012345678")
    private String whatsapp;
    /** 反馈场景的附件对象键。旧客户端的编号也交由对象键规则校验，避免忽略附件后误发纯文字。 */
    @JsonAlias("attachmentNos")
    @Size(max = 3, message = "反馈附件最多3个")
    @Schema(description = "登录与注册问题使用 LOGIN_FEEDBACK，其他问题使用 FEEDBACK。传上传返回的 objectKey，按展示顺序排列，图片和视频合计最多 3 个")
    private List<@NotBlank String> objectKeys;
}
