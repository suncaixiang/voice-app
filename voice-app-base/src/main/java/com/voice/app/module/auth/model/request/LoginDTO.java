package com.voice.app.module.auth.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 登录或注册请求。
 *
 * @author scx
 */
@Schema(description = "登录请求")
public record LoginDTO(
        /** 登录方式：FACEBOOK、GOOGLE、APPLE、GUEST。 */
        @NotBlank
        @Schema(description = "登录方式", allowableValues = {"FACEBOOK", "GOOGLE", "APPLE", "GUEST"}, example = "GOOGLE", requiredMode = Schema.RequiredMode.REQUIRED)
        String method,
        /** 平台身份令牌。游客不传。服务端校验令牌，不采用客户端自报的平台用户号。 */
        @Schema(description = "平台身份令牌。游客登录不传。服务端校验令牌，不采用客户端自报的平台用户号", example = "eyJhbGciOiJSUzI1NiJ9.payload.signature")
        String identityToken
) {
}
