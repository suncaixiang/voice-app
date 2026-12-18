package com.voice.app.module.room.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 设置或替换当前房间密码。
 *
 * @author scx
 */
public record SetRoomPasswordDTO(
        /** 客户端可传房间号核对会话，不能跨房操作。 */
        @Pattern(regexp = "[0-9]{7}") String roomNo,
        /** 只允许输入新密码，保留前导零。 */
        @NotBlank
        @Pattern(regexp = "[0-9]{4}", message = "房间密码须为4位数字")
        @Schema(description = "新密码，4位数字", accessMode = Schema.AccessMode.WRITE_ONLY)
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String password
) {
    /** 避免请求日志记录密码。 */
    @Override
    public String toString() {
        return "SetRoomPasswordDTO[redacted]";
    }
}
