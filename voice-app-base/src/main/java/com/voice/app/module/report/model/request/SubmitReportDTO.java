package com.voice.app.module.report.model.request;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import com.voice.common.bean.AbstractObject;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 单次举报表单，入口决定需要的目标参数。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
@ToString(onlyExplicitlyIncluded = true)
public class SubmitReportDTO extends AbstractObject {
    /** 举报入口。 */
    @NotBlank
    private String source;
    /** 被举报的用户号、房间号或内容编号。 */
    private String targetId;
    /** 消息发送人用户号。 */
    private String targetUserId;
    /** 公屏或房间资料卡对应的房间号。 */
    private String roomNo;
    /** 消息类型。 */
    private String messageType;
    /** 消息原文或原图对象键。 */
    private String messageContent;
    /** 举报原因。 */
    @NotBlank
    private String reasonType;
    /** 举报人补充说明。 */
    private String details;
    /** 有序的截图与录屏对象键。 */
    @Size(max = 3, message = "举报证据最多3个")
    private List<String> objectKeys;
}
