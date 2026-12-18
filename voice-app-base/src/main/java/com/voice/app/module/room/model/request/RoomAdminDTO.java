package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;

/**
 * 房主指定的管理员账号。
 *
 * @author scx
 */
@Schema(description = "房间管理员")
public record RoomAdminDTO(
        /** 兼容旧客户端，仅用于核对会话，不参与选房。 */
        @Pattern(regexp = "[0-9]{7}")
        @Schema(hidden = true)
        String roomNo,
        /** 8 位用户号。 */
        @NotBlank
        @Pattern(regexp = "[0-9]{8}")
        @Schema(description = "8 位用户号", example = "37261948", requiredMode = Schema.RequiredMode.REQUIRED)
        String userId
) {
}
