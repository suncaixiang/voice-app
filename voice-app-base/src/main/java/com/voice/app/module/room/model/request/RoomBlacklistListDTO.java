package com.voice.app.module.room.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 分页查询房间黑名单。
 *
 * @author scx
 */
public record RoomBlacklistListDTO(
        /** 当前房间号。 */
        @NotBlank @Pattern(regexp = "[0-9]{7}") String roomNo,
        /** 上一页游标。 */
        String cursor,
        /** 每页数量。 */
        Integer size) {
}
