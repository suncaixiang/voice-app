package com.voice.app.module.moment.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 动态里的一张图。待审和拒绝位已经换成默认动态图地址。
 *
 * @author scx
 */
@Schema(description = "动态图片")
public record MomentImageVO(
        /** 顺序，从 0 开始。 */
        @Schema(description = "顺序，从 0 开始")
        Integer sort,
        /** 展示地址。待审或拒绝时是默认动态图。 */
        @Schema(description = "展示地址。待审或拒绝时是默认动态图")
        String url,
        /** PENDING 待审，PASSED 通过，REJECTED 拒绝。 */
        @Schema(description = "PENDING待审，PASSED通过，REJECTED拒绝", allowableValues = {"PENDING", "PASSED", "REJECTED"})
        String status
) {
}
