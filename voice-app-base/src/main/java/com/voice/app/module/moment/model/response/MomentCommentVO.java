package com.voice.app.module.moment.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 客户端看到的一条评论。
 *
 * @author scx
 */
@Schema(description = "动态评论")
public record MomentCommentVO(
        /** 评论主键。 */
        @Schema(description = "评论主键")
        Long id,
        /** 评论人 8 位用户号。 */
        @Schema(description = "评论人 8 位用户号")
        String userId,
        /** 评论人昵称。 */
        @Schema(description = "评论人昵称")
        String nickname,
        /** 评论人头像地址。 */
        @Schema(description = "评论人头像地址")
        String avatarUrl,
        /** 正文。 */
        @Schema(description = "正文")
        String content,
        /** 所属一级评论主键。一级评论为空。回复一律挂在一级评论上。 */
        @Schema(description = "所属一级评论主键。一级评论为空。回复一律挂在一级评论上")
        Long parentId,
        /** 被回复者 8 位用户号。一级评论为空。回复某条回复时仍是那条回复的作者。 */
        @Schema(description = "被回复者 8 位用户号。一级评论为空。回复某条回复时仍是那条回复的作者")
        String replyToUserId,
        /** 评论时间。 */
        @Schema(description = "评论时间")
        LocalDateTime created,
        /** 任意一方拉黑时禁止直接互动。 */
        Boolean interactionRestricted
) {
}
