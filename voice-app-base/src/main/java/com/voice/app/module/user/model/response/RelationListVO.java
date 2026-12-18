package com.voice.app.module.user.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 本人名单页。成功不自动已读。
 *
 * @author scx
 */
@Schema(description = "关系名单页")
public record RelationListVO(
        /** 当前页。 */
        @Schema(description = "当前页")
        List<RelationUserVO> items,
        /** 下一页游标。没有下一页时为空。 */
        @Schema(description = "下一页游标。没有下一页时为空")
        String nextCursor,
        /** 这一类名单的红点快照。 */
        @Schema(description = "这一类名单的红点快照")
        RedDotVO redDot
) {
    /**
     * 名单页。名单拷成不可变副本。
     */
    @SuppressWarnings("PMD.UnusedAssignment")
    public RelationListVO {
        items = items == null ? List.of() : List.copyOf(items);
    }

    /**
     * 当前页。返回副本。
     */
    @Override
    public List<RelationUserVO> items() {
        return List.copyOf(items);
    }
}
