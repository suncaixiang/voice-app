package com.voice.app.module.auth.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 关联新的第三方身份，只接受平台和授权凭证。
 *
 * @author scx
 */
@Schema(description = "绑定第三方账号")
public record IdentityBindDTO(
        /** 待绑定的平台。 */
        @NotBlank @Schema(allowableValues = {"GOOGLE", "FACEBOOK", "APPLE"}) String method,
        /** 由客户端完成该平台授权后取得，服务端据此验证归属。 */
        @NotBlank @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) String identityToken) {

    /** 避免日志和校验异常输出授权凭证。 */
    @Override
    public String toString() {
        return "IdentityBindDTO[method=" + method + "]";
    }
}
