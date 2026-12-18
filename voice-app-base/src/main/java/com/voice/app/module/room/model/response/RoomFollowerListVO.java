package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 房间关注人一页。
 *
 * @author scx
 */
@Schema(description = "房间关注人列表页")
public record RoomFollowerListVO(
        /** 当前页。 */
        @Schema(description = "当前页")
        List<RoomFollowerVO> items,
        /** 下一页游标。没有下一页时为空。 */
        @Schema(description = "下一页游标。没有下一页时为空")
        String nextCursor
) {
    /**
     * 名单拷成不可变副本。
     */
    @SuppressWarnings("PMD.UnusedAssignment")
    public RoomFollowerListVO {
        items = items == null ? List.of() : List.copyOf(items);
    }

    /**
     * 当前页。返回副本。
     */
    @Override
    public List<RoomFollowerVO> items() {
        return List.copyOf(items);
    }
}
