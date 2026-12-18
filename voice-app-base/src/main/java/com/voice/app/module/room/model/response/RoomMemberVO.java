package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 房间成员名单上的一个人。
 *
 * @author scx
 */
@Schema(description = "房间成员")
public record RoomMemberVO(
        /** 8 位用户号。 */
        @Schema(description = "8 位用户号", example = "37261948")
        String userId,
        /** 昵称。 */
        @Schema(description = "昵称", example = "Nora")
        String nickname,
        /** 已公开头像地址。 */
        @Schema(description = "已公开头像。空表示使用客户端默认头像")
        String avatarUrl,
        /** 房间身份。 */
        @Schema(description = "房间身份", allowableValues = {"OWNER", "ADMIN", "MEMBER", "GUEST"})
        String roomRole,
        /** 是否仍在本房。 */
        @Schema(description = "是否仍在本房")
        boolean online,
        /** 进房时间。未进房的管理员为空。 */
        @Schema(description = "进房时间，UTC+3。未进房为空")
        LocalDateTime joinedAt
) {
}
