package com.voice.app.module.room.model.response;


/**
 * 黑名单成员。
 *
 * @author scx
 */
public record RoomBlacklistVO(
        /** 用户号。 */
        String userId,
        /** 昵称。 */
        String nickname,
        /** 头像地址。 */
        String avatarUrl,
        /** 拉黑操作用户号。 */
        String operatorUserId,
        /** 拉黑时间。 */
        java.time.LocalDateTime created) {
}
