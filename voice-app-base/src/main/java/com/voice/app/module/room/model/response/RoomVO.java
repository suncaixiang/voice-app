package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 创建房间或个人主页 Track 查询返回的房间号。
 *
 * @author scx
 */
@Schema(description = "房间号")
public record RoomVO(
        /** 7 位房间号。 */
        @Schema(description = "7 位房间号", example = "4829173")
        String roomNo
) {
}
