package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 关注或取消关注房间。
 *
 * @author scx
 */
@Schema(description = "关注或取消关注房间")
public record FollowRoomDTO(
        /** 7 位房间号。 */
        @NotBlank
        @Schema(description = "7 位房间号", example = "4829173", requiredMode = Schema.RequiredMode.REQUIRED)
        String roomNo
) {
}
