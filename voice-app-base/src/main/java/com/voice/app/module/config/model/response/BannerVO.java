package com.voice.app.module.config.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 客户端看到的一条生效 Banner。
 *
 * @author scx
 */
@Schema(description = "Banner")
public record BannerVO(
        /** 主键。 */
        @Schema(description = "主键")
        Long id,
        /** Banner 图的公开地址。 */
        @Schema(description = "Banner 图的公开地址")
        String imageUrl,
        /** 打开方式。 */
        @Schema(description = "INTERNAL 内部页面，EMBEDDED_H5 内嵌 H5，EXTERNAL 系统浏览器", example = "INTERNAL",
                allowableValues = {"INTERNAL", "EMBEDDED_H5", "EXTERNAL"})
        String jumpType,
        /** 内部页面编码。两种 H5 为空。 */
        @Schema(description = "ROOM 房间，PROFILE 个人主页。两种 H5 为空", example = "ROOM",
                allowableValues = {"ROOM", "PROFILE"})
        String pageCode,
        /** 跳转目标。房间号、8 位用户号或 https 地址，和库里的 jump_target 相同。 */
        @Schema(description = "跳转目标。ROOM 为房间号，PROFILE 为 8 位用户号，两种 H5 为 https 地址", example = "1001")
        String jumpTarget
) {
}
