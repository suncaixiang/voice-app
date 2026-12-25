package com.voice.app.module.auth.model.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 查询本人绑定状态，身份由登录上下文提供。
 *
 * @author scx
 */
@Schema(description = "查询本人第三方账号绑定状态，传空对象")
public record IdentityListDTO() {
}
