package com.voice.app.module.user.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 全站在线用户卡片。关注按钮状态由服务端统一判断。
 *
 * @author scx
 */
@Schema(description = "全站在线用户")
public record OnlineUserVO(
        /** 8 位用户号，保留前导零。 */
        @Schema(description = "8 位用户号", example = "01234567")
        String userId,
        /** 用户昵称。 */
        @Schema(description = "昵称", example = "Nora")
        String nickname,
        /** 审核生效后的公开头像。 */
        @Schema(description = "公开头像地址，空时使用客户端默认头像")
        String avatarUrl,
        /** 用户性别，未设置时为空。 */
        @Schema(description = "性别", allowableValues = {"MALE", "FEMALE", "UNDISCLOSED"})
        String gender,
        /** 周岁，生日缺失时为空。 */
        @Schema(description = "按 UTC+3 当天计算的周岁", example = "24")
        Integer age,
        /** 用户所属国家代码。 */
        @Schema(description = "国家 ISO alpha2", example = "SA")
        String countryCode,
        /** 当前启用的国家国旗。 */
        @Schema(description = "国旗公开地址，国家停用或缺图时为空")
        String countryFlagUrl,
        /** 当前登录人是否应看到关注按钮。 */
        @Schema(description = "双方账号正常且我尚未关注对方时为 true，含可回关的用户", example = "true")
        boolean followable) {
}
