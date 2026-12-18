package com.voice.app.module.auth.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 登录接口返回的凭证和账号。
 *
 * @author scx
 */
@Schema(description = "登录结果")
public record LoginVO(
        /** 凭证类型，固定 Bearer。 */
        @Schema(description = "凭证类型，固定 Bearer", example = "Bearer")
        String tokenType,
        /** 访问凭证。请求头使用 Authorization: Bearer {accessToken}。 */
        @Schema(description = "访问凭证。请求头使用 Authorization: Bearer {accessToken}", example = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQ")
        String accessToken,
        /** 刷新凭证。只在刷新接口提交，不要放进 Authorization 或 URL。 */
        @Schema(description = "刷新凭证。只在刷新接口提交，不要放进 Authorization 或 URL", example = "ZYXWVUTSRQPONMLKJIHGFEDCBAzyxwvutsrqponmlk")
        String refreshToken,
        /** Access Token 剩余秒数。 */
        @Schema(description = "Access Token 剩余秒数", example = "1800")
        long expiresIn,
        /** Refresh Token 和登录会话的剩余秒数。 */
        @Schema(description = "Refresh Token 和登录会话的剩余秒数", example = "2592000")
        long refreshExpiresIn,
        /** 登录会话到期时间，Unix 毫秒。有效业务请求会把它顺延。 */
        @Schema(description = "登录会话到期时间，Unix 毫秒。有效业务请求会把它顺延", example = "1767484800000")
        long expireAt,
        /** 当前账号。 */
        @Schema(description = "当前账号")
        AccountVO account,
        /** 根据本次登录 IP 判定的国家代码。只用于预填，不写入账号。 */
        @Schema(description = "根据本次登录 IP 判定的国家代码。只用于预填，不写入账号。查不到或国家未启用时为空", example = "SA")
        String suggestedCountryCode
) {
}
