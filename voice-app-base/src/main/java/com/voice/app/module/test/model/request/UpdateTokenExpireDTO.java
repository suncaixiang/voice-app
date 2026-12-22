package com.voice.app.module.test.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * 指定测试目标账号及本次登录允许保留的秒数。
 *
 * @author scx
 */
@Schema(description = "缩短 App 登录凭证的剩余有效期")
public record UpdateTokenExpireDTO(
        /** 目标账号的 8 位用户号，保留前导零。 */
        @NotNull
        @Pattern(regexp = "[0-9]{8}", message = "用户号必须为 8 位数字")
        @Schema(description = "目标用户号", example = "01234567")
        String userId,
        /** 从本次操作开始算起，已有凭证到期更早时保留原截止时间。 */
        @NotNull
        @Positive(message = "剩余有效期必须大于 0 秒")
        @Schema(description = "剩余有效期上限，单位秒", example = "30")
        Integer expireSeconds
) {
}
