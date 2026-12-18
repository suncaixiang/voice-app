package com.voice.app.module.auth.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 刷新接口返回的一对新凭证。
 *
 * @author scx
 */
@Schema(description = "刷新结果")
public record RefreshVO(
        /** 凭证类型，固定 Bearer。 */
        @Schema(description = "凭证类型，固定 Bearer", example = "Bearer")
        String tokenType,
        /** 新的访问凭证。 */
        @Schema(description = "新的访问凭证", example = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQ")
        String accessToken,
        /** 新的刷新凭证。旧的 Refresh Token 同时失效。 */
        @Schema(description = "新的刷新凭证。旧的 Refresh Token 同时失效", example = "ZYXWVUTSRQPONMLKJIHGFEDCBAzyxwvutsrqponmlk")
        String refreshToken,
        /** 新 Access Token 剩余秒数。 */
        @Schema(description = "新 Access Token 剩余秒数", example = "1800")
        long expiresIn,
        /** 登录会话剩余秒数。刷新本身不会把它延长。 */
        @Schema(description = "登录会话剩余秒数。刷新本身不会把它延长", example = "2592000")
        long refreshExpiresIn
) {
}
