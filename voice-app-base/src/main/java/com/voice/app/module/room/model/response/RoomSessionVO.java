package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 房间会话及听众凭证。
 *
 * @author scx
 */
@Schema(description = "房间会话")
public record RoomSessionVO(
        /** 7 位房间号。 */
        @Schema(description = "7 位房间号", example = "4829173")
        String roomNo,
        /** 房间会话编号。 */
        @Schema(description = "房间会话编号")
        String sessionId,
        /** 房间身份。 */
        @Schema(description = "房间身份", allowableValues = {"OWNER", "ADMIN", "MEMBER", "GUEST"})
        String roomRole,
        /** 是否已确认进房。 */
        @Schema(description = "是否已确认进房")
        boolean confirmed,
        /** 当前在线人数。 */
        @Schema(description = "当前在线人数")
        long onlineCount,
        /** 成员状态版本。 */
        @Schema(description = "成员状态版本")
        long version,
        /** 当前会话的声网用户编号。 */
        @Schema(description = "当前会话的声网用户编号")
        int rtcUid,
        /** 声网应用编号。 */
        @Schema(description = "声网应用编号")
        String rtcAppId,
        /** 听众频道。 */
        @Schema(description = "听众频道")
        String rtcChannel,
        /** 仅申请进房时返回的听众凭证。 */
        @Schema(description = "仅申请进房时返回的听众凭证")
        String rtcToken,
        /** 凭证有效秒数。 */
        @Schema(description = "凭证有效秒数")
        Integer rtcTtl
) {
    /**
     * 避免日志记下会话编号和声网凭证。
     */
    @Override
    public String toString() {
        return "RoomSessionVO[roomNo=" + roomNo + "]";
    }
}
