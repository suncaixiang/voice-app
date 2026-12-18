package com.voice.app.module.user.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 全站在线用户的一页，按上线顺序从新到旧。
 *
 * @author scx
 */
@Schema(description = "全站在线用户列表页")
public record OnlineUserListVO(
        /** 当前页的可展示用户。 */
        @Schema(description = "当前页在线用户")
        List<OnlineUserVO> items,
        /** 下一页起点。 */
        @Schema(description = "下一页游标，空时表示结束")
        String nextCursor) {
    /** 固化本页快照，避免后续修改影响已经组装的响应。 */
    public OnlineUserListVO(List<OnlineUserVO> items, String nextCursor) {
        this.items = List.copyOf(items);
        this.nextCursor = nextCursor;
    }

    /** 对外只提供不可修改的名单。 */
    @Override
    public List<OnlineUserVO> items() {
        return List.copyOf(items);
    }
}
