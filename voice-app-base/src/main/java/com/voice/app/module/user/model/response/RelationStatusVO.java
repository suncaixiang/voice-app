package com.voice.app.module.user.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 登录者看对方的关系。
 *
 * @author scx
 */
@Schema(description = "两人关系")
public record RelationStatusVO(
        /** 0 无、1 已关注、2 被关注、3 好友。 */
        @Schema(description = "登录者视角的关系。0 无、1 已关注、2 被关注、3 好友", example = "3")
        Integer relationStatus,
        /** 本人主动拉黑。 */
        Boolean blockedByMe,
        /** 任意一方拉黑时禁止直接互动。 */
        Boolean interactionRestricted
) {
}
