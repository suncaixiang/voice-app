package com.voice.app.module.room.model.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/**
 * 房间公开资料，密码房只展示准入方式。
 *
 * @author scx
 */
@Schema(description = "房间详情")
public record RoomDetailVO(
        /** 7 位房间号。 */
        @Schema(description = "7 位房间号", example = "4829173")
        String roomNo,
        /** 房主 8 位用户号。 */
        @Schema(description = "房主 8 位用户号", example = "37261948")
        String ownerUserId,
        /** 房间名称。 */
        @Schema(description = "房间名称", example = "Night Talk")
        String roomName,
        /** 当前查看人可见的封面地址。 */
        @Schema(description = "封面待审时仅提交人可见新图，其他人看旧图或默认图。空时使用客户端默认图")
        String coverUrl,
        /** 有权查看的封面对象键，编辑时原样回传。 */
        String coverKey,
        /** 已选择的背景图对象键。 */
        String backgroundKey,
        /** 房间公告。 */
        String announcement,
        /** 背景图地址。 */
        @Schema(description = "背景图地址。空表示使用客户端默认图")
        String backgroundUrl,
        /** 简介。 */
        @Schema(description = "简介。空表示没有简介")
        String introduction,
        /** 国家代码。 */
        @Schema(description = "国家 ISO alpha2", example = "SA")
        String countryCode,
        /** 准入方式。 */
        @Schema(description = "准入方式", allowableValues = {"OPEN", "PASSWORD"}, example = "OPEN")
        String accessType,
        /** 麦位数。 */
        @Schema(description = "麦位数", example = "12")
        Integer seatCount,
        /** 自由上麦或排麦。 */
        @Schema(description = "上麦方式", allowableValues = {"FREE", "QUEUE"})
        String seatMode,
        /** 排麦批准方式。 */
        @Schema(description = "排麦批准方式", allowableValues = {"AUTO", "MANUAL"})
        String queueMode,
        /** 仅房主有申请时可见。 */
        @Schema(description = "最近一次解散申请状态，未申请或非房主为空", allowableValues = {"PENDING", "REJECTED"})
        String dissolveReviewStatus,
        /** 待审核时的自动解散时间。 */
        @Schema(description = "仅房主待审时返回的到期时间，UTC+3")
        LocalDateTime dissolveExpireTime,
        /** 仅当前封面提交人可见。 */
        @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
        @Schema(allowableValues = {"PENDING", "PASSED", "REJECTED"})
        String coverReviewStatus
) {
}
