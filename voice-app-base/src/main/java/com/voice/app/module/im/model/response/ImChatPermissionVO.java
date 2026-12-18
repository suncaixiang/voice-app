package com.voice.app.module.im.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 当前账号是否可以和对方开私聊。资料走 profiles。
 *
 * @author scx
 */
@Schema(description = "私聊权限")
public record ImChatPermissionVO(
        /** 允许私聊为 true。不允许走错误码，不会返回 false。 */
        @Schema(description = "是否允许私聊", example = "true")
        Boolean allowed
) {
}
