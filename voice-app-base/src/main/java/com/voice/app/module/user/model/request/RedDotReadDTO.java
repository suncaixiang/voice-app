package com.voice.app.module.user.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 把一类红点标成已读。readVersion 不能超过最新版本。
 *
 * @author scx
 */
@Schema(description = "红点已读")
public record RedDotReadDTO(
        /** FOLLOWING、FOLLOWER、FRIEND。 */
        @NotBlank
        @Schema(description = "红点类型", allowableValues = {"FOLLOWING", "FOLLOWER", "FRIEND"},
                example = "FOLLOWER", requiredMode = Schema.RequiredMode.REQUIRED)
        String type,
        /** 客户端看到的已读版本。JSON 用字符串。 */
        @NotNull
        @Schema(description = "已读版本。JSON 用字符串", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
        String readVersion
) {
}
