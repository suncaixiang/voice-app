package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 确认进房或退出指定会话。
 *
 * @author scx
 */
@Schema(description = "房间会话")
public record RoomSessionDTO(
        /** 7 位房间号。 */
        @NotBlank
        @Schema(description = "7 位房间号", example = "4829173", requiredMode = Schema.RequiredMode.REQUIRED)
        String roomNo
) {
}
