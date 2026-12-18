package com.voice.app.module.user.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 关注、粉丝和好友数量。上限只在自己的个人中心出现。
 *
 * @author scx
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "关注统计")
public record UserStatisticsVO(
        /** 关注数。 */
        @Schema(description = "关注数", example = "12")
        Integer followingCount,
        /** 粉丝数。 */
        @Schema(description = "粉丝数", example = "34")
        Long followerCount,
        /** 好友数。 */
        @Schema(description = "好友数", example = "5")
        Integer friendCount,
        /** 关注上限。别人主页不返回。 */
        @Schema(description = "关注上限。别人主页不返回", example = "1000")
        Integer followingLimit,
        /** 好友上限。别人主页不返回。 */
        @Schema(description = "好友上限。别人主页不返回", example = "500")
        Integer friendLimit
) {
}
