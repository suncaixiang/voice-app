package com.voice.app.module.im.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 聊天列表需要的公开资料。没有等级。
 *
 * @author scx
 */
@Schema(description = "聊天资料")
public record ImProfileVO(
        /** 8 位展示号。 */
        @Schema(description = "8 位用户 ID", example = "37261948")
        String userId,
        /** 声网 username。无本地行时仍按规则算出。 */
        @Schema(description = "声网 username", example = "u100001")
        String imUserId,
        /** 昵称。 */
        @Schema(description = "昵称", example = "Nora")
        String nickname,
        /** 已公开头像地址。 */
        @Schema(description = "已公开头像。空表示使用客户端默认头像")
        String avatarUrl,
        /** 当前是否在线。 */
        @Schema(description = "当前是否在线。来自本系统 Presence，不是声网", example = "true")
        Boolean online,
        /** 任意一方拉黑时禁止直接互动。 */
        Boolean interactionRestricted
) {
}
