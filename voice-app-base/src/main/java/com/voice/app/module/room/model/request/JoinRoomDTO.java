package com.voice.app.module.room.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 申请进房或续签听众凭证。
 *
 * @author scx
 */
@Schema(description = "申请进房")
public record JoinRoomDTO(
        /** 7 位房间号。 */
        @NotBlank
        @Pattern(regexp = "[0-9]{7}")
        @Schema(description = "7 位房间号", example = "4829173", requiredMode = Schema.RequiredMode.REQUIRED)
        String roomNo,
        /** 仅密码房新申请需要，保留前导零。 */
        @Pattern(regexp = "(?:[0-9]{4})?", message = "房间密码须为4位数字")
        @Schema(description = "房间密码，4位数字", accessMode = Schema.AccessMode.WRITE_ONLY)
        @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
        String password
) {
    /** 兼容只传房间号的进房调用。 */
    public JoinRoomDTO(String roomNo) {
        this(roomNo, null);
    }

    /** 请求日志不记录房间密码。 */
    @Override
    public String toString() {
        return "JoinRoomDTO[roomNo=" + roomNo + "]";
    }
}
