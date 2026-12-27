package com.voice.app.module.auth.model.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 登录页设备记录查询，设备号由公共请求头提供。
 *
 * @author scx
 */
@Schema(description = "查询当前设备是否使用过三方登录，传空对象")
public record GuestLoginCheckDTO() {
}
