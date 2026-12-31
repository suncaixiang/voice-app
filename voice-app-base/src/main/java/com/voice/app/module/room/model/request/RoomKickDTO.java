package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 在当前房间踢出指定成员。
 *
 * @author scx
 */
@Schema(description = "踢出房间")
public record RoomKickDTO(
        /** 用于核对操作人会话的七位房间号。 */
        @NotBlank @Pattern(regexp = "[0-9]{7}")
        @Schema(description = "当前房间号", example = "0123456")
        String roomNo,
        /** 被踢成员的八位用户号，允许游客。 */
        @NotBlank @Pattern(regexp = "[0-9]{8}")
        @Schema(description = "目标用户号", example = "37261949")
        String userId
) {
}
