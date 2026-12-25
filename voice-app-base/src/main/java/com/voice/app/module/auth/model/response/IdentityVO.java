package com.voice.app.module.auth.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 账号设置页的单个平台及当前操作资格。
 *
 * @author scx
 */
@Schema(description = "第三方账号绑定状态")
public record IdentityVO(
        /** 平台编码。 */
        @Schema(allowableValues = {"GOOGLE", "FACEBOOK", "APPLE"}) String method,
        /** 是否已经关联本人账号。 */
        @Schema(description = "是否已绑定") boolean bound,
        /** 当前是否允许解绑。 */
        @Schema(description = "是否允许解绑") boolean canUnbind) {
}
