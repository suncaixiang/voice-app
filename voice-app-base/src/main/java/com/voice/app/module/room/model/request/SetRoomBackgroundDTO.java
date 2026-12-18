package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 房主或管理员为当前房间选择已启用的背景图。
 *
 * @author scx
 */
public record SetRoomBackgroundDTO(
        /** 可选房间号，仅用于核对当前房间会话。 */
        @Pattern(regexp = "[0-9]{7}")
        @Schema(description = "当前房间号，选填", example = "0123456")
        String roomNo,
        /** 取自房间背景图库的对象键。 */
        @NotBlank
        @Size(max = 128)
        @Schema(description = "房间背景图库返回的 objectKey", requiredMode = Schema.RequiredMode.REQUIRED)
        String backgroundKey
) {
}
