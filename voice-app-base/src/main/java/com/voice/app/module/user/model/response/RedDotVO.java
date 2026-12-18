package com.voice.app.module.user.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 一类红点。版本字段是字符串。
 *
 * @author scx
 */
@Schema(description = "红点")
public record RedDotVO(
        /** FOLLOWING、FOLLOWER、FRIEND。 */
        @Schema(description = "红点类型", allowableValues = {"FOLLOWING", "FOLLOWER", "FRIEND"}, example = "FOLLOWER")
        String type,
        /** 是否有未读。 */
        @Schema(description = "是否有未读", example = "true")
        Boolean hasRedDot,
        /** 最新版本。 */
        @Schema(description = "最新版本", example = "3")
        String latestVersion,
        /** 已读版本。 */
        @Schema(description = "已读版本", example = "1")
        String readVersion,
        /** 未读数量。 */
        @Schema(description = "未读数量", example = "2")
        Long unreadCount
) {
}
