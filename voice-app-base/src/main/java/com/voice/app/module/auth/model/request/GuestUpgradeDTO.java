package com.voice.app.module.auth.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 游客转正的第三方授权信息，账号和房间由服务端确定。
 *
 * @author scx
 */
@Schema(description = "游客转正")
public record GuestUpgradeDTO(
        /** 正式账号的首个登录平台。 */
        @NotBlank @Schema(allowableValues = {"GOOGLE", "FACEBOOK", "APPLE"}) String method,
        /** 由平台授权获得，校验方式与正式登录一致。 */
        @NotBlank @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) String identityToken) {

    /** 防止校验异常输出平台凭证。 */
    @Override
    public String toString() {
        return "GuestUpgradeDTO[method=" + method + "]";
    }
}
