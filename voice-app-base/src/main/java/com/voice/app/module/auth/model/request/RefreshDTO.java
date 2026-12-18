package com.voice.app.module.auth.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 刷新登录凭证。只在这个接口里提交 Refresh Token。
 *
 * @author scx
 */
@Schema(description = "刷新登录凭证")
public record RefreshDTO(
        /** 刷新凭证。不要放进 Authorization，也不要放进 URL。 */
        @NotBlank
        @Schema(description = "刷新凭证。不要放进 Authorization，也不要放进 URL", requiredMode = Schema.RequiredMode.REQUIRED)
        String refreshToken
) {
}
