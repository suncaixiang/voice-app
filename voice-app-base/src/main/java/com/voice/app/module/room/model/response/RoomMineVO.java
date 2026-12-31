package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 当前登录人名下的有效房间和客户端建房资格。
 *
 * @author scx
 */
@Schema(description = "我的房间")
public record RoomMineVO(
        /** 账号符合建房条件且从未建房时为真。 */
        @Schema(description = "当前能否创建房间，解散后仍为 false")
        boolean canCreate,
        /** 与按房间号查询的房主详情一致。 */
        @Schema(description = "名下有效房间，从未建房或已解散时为空")
        RoomDetailVO room
) {
}
