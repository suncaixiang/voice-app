package com.voice.app.module.room.model.request;

import jakarta.validation.constraints.Pattern;

/**
 * 取消当前房间密码，允许客户端额外核对目标房间。
 *
 * @author scx
 */
public record RemoveRoomPasswordDTO(
        /** 可选房间号，只用于核对当前会话。 */
        @Pattern(regexp = "[0-9]{7}") String roomNo
) {
}
