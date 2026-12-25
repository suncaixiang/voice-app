package com.voice.app.module.auth.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 解除本人指定平台的绑定。
 *
 * @author scx
 */
@Schema(description = "解绑第三方账号")
public record IdentityUnbindDTO(
        /** 仅解除所选平台，至少保留一个登录方式。 */
        @NotBlank @Schema(allowableValues = {"GOOGLE", "FACEBOOK", "APPLE"}) String method) {
}
