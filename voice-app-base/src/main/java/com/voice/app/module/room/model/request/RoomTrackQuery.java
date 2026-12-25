package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 个人主页 Track 查询的目标用户。
 *
 * @author scx
 */
@Schema(description = "个人主页 Track 查询房间")
public record RoomTrackQuery(
        /** 被浏览用户的 8 位用户号。 */
        @NotBlank
        @Pattern(regexp = "[0-9]{8}")
        @Schema(description = "被浏览用户的 8 位用户号", example = "37261948", requiredMode = Schema.RequiredMode.REQUIRED)
        String userId
) {
}
