package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 房间列表里的一条。
 *
 * @author scx
 */
@Schema(description = "房间卡片")
public record RoomCardVO(
        /** 7 位房间号。 */
        @Schema(description = "7 位房间号", example = "4829173")
        String roomNo,
        /** 房间名称。 */
        @Schema(description = "房间名称", example = "Night Talk")
        String roomName,
        /** 当前查看人可以展示的封面地址。 */
        @Schema(description = "按查看人选择的封面地址。待审时提交人预览新图，其余用户看到旧图或默认图，空时使用客户端占位图")
        String coverUrl,
        /** 背景图地址。 */
        @Schema(description = "背景图地址。空表示使用客户端默认图")
        String backgroundUrl,
        /** 国家代码。 */
        @Schema(description = "国家 ISO alpha2", example = "SA")
        String countryCode,
        /** 房间所属国家的国旗公开地址。 */
        @Schema(description = "按房间国家代码匹配的国旗地址，国家停用或缺图时为空")
        String countryFlagUrl,
        /** 准入方式。 */
        @Schema(description = "准入方式", allowableValues = {"OPEN", "PASSWORD"}, example = "OPEN")
        String accessType,
        /** 已确认在房的总人数，空房为零。 */
        @Schema(description = "已确认在房的总人数，与可展示的头像数量无关", example = "12")
        long onlineCount,
        /** 在线成员头像轮播所用的公开地址。 */
        @Schema(description = "按进房顺序最多返回 9 张可见头像，无图时返回空数组。客户端同时展示最多 3 张，超过 3 张时本地轮播")
        List<String> onlineAvatarUrls
) {
    /** 固化卡片头像列表，空房和没有公开头像的房间均返回空数组。 */
    @SuppressWarnings("PMD.UnusedAssignment")
    public RoomCardVO {
        onlineAvatarUrls = onlineAvatarUrls == null ? List.of() : List.copyOf(onlineAvatarUrls);
    }

    /** 返回不可变的头像地址列表。 */
    @Override
    public List<String> onlineAvatarUrls() {
        return List.copyOf(onlineAvatarUrls);
    }
}
