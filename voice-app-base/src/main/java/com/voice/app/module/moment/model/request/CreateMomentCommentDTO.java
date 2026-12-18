package com.voice.app.module.moment.model.request;

import com.voice.common.bean.AbstractObject;
import lombok.Data;
import lombok.EqualsAndHashCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 发表评论或回复。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "发表评论")
public class CreateMomentCommentDTO extends AbstractObject {
    /** 评论正文。不可为空，最长 500 个字素。屏蔽词会换成 **。 */
    @NotBlank
    @Schema(description = "评论正文。去掉首尾空格后最多 500 个字符，屏蔽词会换成 **", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;
    /** 被回复的评论主键。一级评论不传。点回复时也传那条回复的 id，服务端会挂到一级评论下。 */
    @Schema(description = "被回复的评论主键。一级评论不传。点回复时也传那条回复的 id，服务端会挂到一级评论下")
    private Long parentId;
}
