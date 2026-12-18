package com.voice.app.module.user.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 关注、粉丝或好友名单上的一个人。
 *
 * @author scx
 */
@Schema(description = "关系名单用户")
public record RelationUserVO(
        /** 8 位用户号。 */
        @Schema(description = "8 位用户 ID", example = "37261948")
        String userId,
        /** 昵称。 */
        @Schema(description = "昵称", example = "Nora")
        String nickname,
        /** 已公开头像地址。 */
        @Schema(description = "已公开头像。空表示使用客户端默认头像")
        String avatarUrl,
        /** 当前是否在线。 */
        @Schema(description = "当前是否在线", example = "true")
        Boolean online,
        /** 登录者视角的关系。 */
        @Schema(description = "登录者视角的关系。0 无、1 已关注、2 被关注、3 好友", example = "1")
        Integer relationStatus,
        /** 本条关系时间。 */
        @Schema(description = "本条关系时间，UTC+3")
        LocalDateTime relationCreatedAt
) {
}
