package com.voice.app.module.room;

import com.voice.room.enums.RoomRole;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 要求已确认的房间会话。默认接受所有在房身份，非空时只允许列出的身份。
 *
 * @author scx
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Parameter(name = RequireRoomSession.HEADER, in = ParameterIn.HEADER, required = true, description = "已确认的房间会话编号")
public @interface RequireRoomSession {
    /** 客户端仅在房间相关请求中携带。 */
    String HEADER = "X-Room-Session-Id";

    /** 多个身份满足其一即可。 */
    RoomRole[] roles() default {};

    /** 类和方法均允许时游客才能访问。 */
    boolean allowGuest() default true;
}
