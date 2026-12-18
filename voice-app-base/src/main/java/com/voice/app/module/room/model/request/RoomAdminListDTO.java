package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;

/**
 * 查询房间管理员名单。
 *
 * @author scx
 */
@Schema(description = "房间管理员名单")
public record RoomAdminListDTO(
        /** 兼容旧客户端，仅用于核对会话，不参与选房。 */
        @Pattern(regexp = "[0-9]{7}")
        @Schema(hidden = true)
        String roomNo
) {
}
