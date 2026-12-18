package com.voice.app.module.im.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 签给 Chat SDK 的凭证。不含 App Token。
 *
 * @author scx
 */
@Schema(description = "声网 Chat 用户凭证")
public record ImCredentialVO(
        /** 声网 App ID。 */
        @Schema(description = "声网 App ID", example = "970ca35de60c44645bbae8a215061b33")
        String appId,
        /** 声网 username。 */
        @Schema(description = "声网 username", example = "u100001")
        String imUserId,
        /** Chat User Token。 */
        @Schema(description = "Chat User Token。不要放进业务 Authorization")
        String token,
        /** 过期时间，Unix 毫秒。 */
        @Schema(description = "过期时间，Unix 毫秒", example = "1767484800000")
        long expireAt
) {
}
