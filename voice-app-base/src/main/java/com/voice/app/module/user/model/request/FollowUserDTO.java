package com.voice.app.module.user.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 关注、取消关注或移除粉丝。userId 是对方的 8 位用户号。
 *
 * @author scx
 */
@Schema(description = "关注、取消关注或移除粉丝")
public record FollowUserDTO(
        /** 对方 8 位用户号。 */
        @NotBlank
        @Schema(description = "对方 8 位用户 ID", example = "37261948", requiredMode = Schema.RequiredMode.REQUIRED)
        String userId
) {
}
