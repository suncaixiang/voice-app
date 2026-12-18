package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 启用中的房间背景。建房和换图时选用 objectKey。
 *
 * @author scx
 */
@Schema(description = "房间背景")
public record RoomBackgroundVO(
        /** 名称。 */
        @Schema(description = "名称。客户端可展示")
        String name,
        /** 对象键。 */
        @Schema(description = "对象键。建房和换图时作为 backgroundKey 提交")
        String objectKey,
        /** 公开地址。 */
        @Schema(description = "公开地址")
        String imageUrl
) {
}
