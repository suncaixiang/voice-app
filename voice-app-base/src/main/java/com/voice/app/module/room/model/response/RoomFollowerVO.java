package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 房间关注人名单上的一个人。
 *
 * @author scx
 */
@Schema(description = "房间关注人")
public record RoomFollowerVO(
        /** 8 位用户号。 */
        @Schema(description = "8 位用户 ID", example = "37261948")
        String userId,
        /** 昵称。 */
        @Schema(description = "昵称", example = "Nora")
        String nickname,
        /** 已公开头像地址。 */
        @Schema(description = "已公开头像。空表示使用客户端默认头像")
        String avatarUrl,
        /** 关注时间。 */
        @Schema(description = "关注时间，UTC+3")
        LocalDateTime followedAt
) {
}
