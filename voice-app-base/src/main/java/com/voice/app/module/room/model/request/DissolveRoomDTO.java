package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 申请解散房间。房主须已确认进入该房间。
 *
 * @author scx
 */
@Schema(description = "申请解散房间")
public record DissolveRoomDTO(
        /** 核对当前会话，避免切房后误提交申请。 */
        @NotBlank
        @Schema(description = "7 位房间号", example = "4829173", requiredMode = Schema.RequiredMode.REQUIRED)
        String roomNo
) {
}
