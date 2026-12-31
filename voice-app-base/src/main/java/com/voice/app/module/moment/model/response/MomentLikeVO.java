package com.voice.app.module.moment.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 客户端动态点赞用户的展示资料。
 *
 * @author scx
 */
@Schema(description = "动态点赞用户")
public record MomentLikeVO(
        /** 点赞人的业务用户号。 */
        @Schema(description = "8 位用户号", example = "01234567") String userId,
        /** 点赞人昵称。 */
        @Schema(description = "昵称") String nickname,
        /** 当前查看人可见的头像地址。 */
        @Schema(description = "头像地址，空时使用客户端默认头像") String avatarUrl,
        /** 本次点赞的时间。 */
        @Schema(description = "点赞时间，UTC+3") LocalDateTime likedAt) {
}
