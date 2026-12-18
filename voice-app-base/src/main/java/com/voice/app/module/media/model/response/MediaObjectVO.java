package com.voice.app.module.media.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 媒体上传结果，图片和视频共用同一返回结构。
 *
 * @author scx
 */
@Schema(description = "上传结果")
public record MediaObjectVO(
        /** 对象键。 */
        @Schema(description = "对象键")
        String objectKey,
        /** 按对象键生成的展示地址，未配置域名时为空。 */
        @Schema(description = "公开地址。未公开时为空")
        String url
) {
}
