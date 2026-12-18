package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 房间成员或管理员一页。
 *
 * @author scx
 */
@Schema(description = "房间成员列表页")
public record RoomMemberListVO(
        /** 当前页。 */
        @Schema(description = "当前页")
        List<RoomMemberVO> items,
        /** 下一页游标。没有下一页时为空。 */
        @Schema(description = "下一页游标。没有下一页时为空")
        String nextCursor,
        /** 成员状态版本。推送去重用。 */
        @Schema(description = "成员状态版本")
        long version
) {
    /**
     * 名单拷成不可变副本。
     */
    @SuppressWarnings("PMD.UnusedAssignment")
    public RoomMemberListVO {
        items = items == null ? List.of() : List.copyOf(items);
    }

    /**
     * 当前页。返回副本。
     */
    @Override
    public List<RoomMemberVO> items() {
        return List.copyOf(items);
    }
}
