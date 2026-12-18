package com.voice.app.module.moment.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 动态列表页。
 *
 * @author scx
 */
@Schema(description = "动态列表页")
public record MomentListVO(
        /** 当前页。 */
        @Schema(description = "当前页")
        List<MomentVO> items,
        /** 下一页游标。没有下一页时为空。 */
        @Schema(description = "下一页游标。没有下一页时为空")
        String nextCursor
) {
    /**
     * 名单拷成不可变副本。
     */
    @SuppressWarnings("PMD.UnusedAssignment")
    public MomentListVO {
        items = items == null ? List.of() : List.copyOf(items);
    }

    /**
     * 当前页。返回副本。
     */
    @Override
    public List<MomentVO> items() {
        return List.copyOf(items);
    }
}
