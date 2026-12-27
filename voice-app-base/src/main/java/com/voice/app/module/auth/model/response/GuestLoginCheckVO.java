package com.voice.app.module.auth.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 登录页判断是否展示游客登录入口。
 *
 * @author scx
 */
@Schema(description = "当前设备的三方登录记录标记")
public record GuestLoginCheckVO(
        /** 当前设备是否成功使用过第三方登录或游客转正。 */
        @Schema(description = "使用过三方登录或转正时为 true") boolean hasThirdPartyLogin) {
}
