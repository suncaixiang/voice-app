package com.voice.app.module.moment.model.request;

import com.voice.common.bean.AbstractObject;
import lombok.Data;
import lombok.EqualsAndHashCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 发布动态。正文和图片不能都空。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "发布动态")
public class PublishMomentDTO extends AbstractObject {
    /** 正文。可空，最长 2000 个字素。屏蔽词会换成 **。 */
    @Schema(description = "正文。可空，去掉首尾空格后最多 2000 个字符，屏蔽词会换成 **", example = "Hello")
    private String content;
    /** 动态图对象键。最多 9 张。 */
    @Size(max = 9)
    @Schema(description = "动态图对象键。使用上传接口 scene=MOMENT 返回的 objectKey，最多 9 张")
    private List<String> objectKeys;
}
