package com.voice.app.module.auth.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.voice.app.module.user.model.response.RedDotVO;
import com.voice.app.module.user.model.response.UserStatisticsVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 返回给客户端的账号。
 *
 * @author scx
 */
@Schema(description = "账号")
public record AccountVO(
        /** 8 位用户号。 */
        @Schema(description = "8 位用户 ID", example = "37261948")
        String userId,
        /** 账号类型：GUEST 或 REGULAR。 */
        @Schema(description = "账号类型", allowableValues = {"GUEST", "REGULAR"}, example = "REGULAR")
        String accountType,
        /** 账号状态。 */
        @Schema(description = "账号状态", allowableValues = {"INCOMPLETE", "NORMAL", "BANNED", "CANCELLED"}, example = "INCOMPLETE")
        String status,
        /** 首次注册方式，当前绑定通过账号绑定接口查询。 */
        @Schema(description = "首次注册方式", allowableValues = {"FACEBOOK", "GOOGLE", "APPLE", "GUEST"}, example = "GOOGLE")
        String loginMethod,
        /** 昵称。游客为 Guest 加 4 或 5 个英文字母。 */
        @Schema(description = "昵称。游客为 Guest 加 4 或 5 个英文字母", example = "Nora")
        String nickname,
        /** 简介。空表示没有简介。 */
        @Schema(description = "简介。空表示没有简介", example = "Hello")
        String introduction,
        /** 当前查看人看到的头像地址。待审时本人看新图，其他人看旧图或默认图，拒绝后使用默认图。 */
        @Schema(description = "当前查看人看到的头像。待审时本人看新图，其他人看旧图或默认图，拒绝后使用默认图。空表示使用客户端默认头像", example = "https://cdn.example.com/avatar/20261207/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg")
        String avatarUrl,
        /** 当前查看人看到的背景图地址。待审时本人看新图，其他人看旧图或默认图，拒绝后使用默认图。 */
        @Schema(description = "当前查看人看到的背景图。待审时本人看新图，其他人看旧图或默认图，拒绝后使用默认图。空表示没有背景图", example = "https://cdn.example.com/background/20261207/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg")
        String backgroundUrl,
        /** 性别。游客为空。 */
        @Schema(description = "性别。游客为空", allowableValues = {"MALE", "FEMALE", "UNDISCLOSED"}, example = "FEMALE")
        String gender,
        /** 出生日期，格式 yyyy-MM-dd。游客为空。 */
        @Schema(description = "出生日期，格式 yyyy-MM-dd。游客为空", example = "2000-01-15")
        String birthDate,
        /** 国家代码。 */
        @Schema(description = "国家代码", example = "SA")
        String countryCode,
        /** 当前是否有仍有效的实时连接。Redis 失败时接口返回 503，不会把人标成离线。 */
        @Schema(description = "当前是否在线", example = "true")
        Boolean online,
        /** 关注、粉丝、好友数量。自己的个人中心还带上限。 */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "关注、粉丝、好友数量。自己的个人中心还带上限")
        UserStatisticsVO statistics,
        /** 登录者看对方的关系。自己的个人中心不返回。 */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "登录者看对方的关系。0 无、1 已关注、2 被关注、3 好友。自己的个人中心不返回")
        Integer relationStatus,
        /** 三类红点。只有自己的个人中心返回。 */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "三类红点。只有自己的个人中心返回")
        List<RedDotVO> redDots,
        /** 本人头像编辑键，默认图和拒绝图为空。 */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String avatarKey,
        /** 本人背景编辑键，默认图和拒绝图为空。 */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String backgroundKey,
        /** 本人头像当前生效的审核结论。 */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(allowableValues = {"PENDING", "PASSED", "REJECTED"})
        String avatarReviewStatus,
        /** 本人背景当前生效的审核结论。 */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(allowableValues = {"PENDING", "PASSED", "REJECTED"})
        String backgroundReviewStatus
) {
    /**
     * 红点名单拷成不可变副本。空表示别人主页不返回红点。
     */
    @SuppressWarnings("PMD.UnusedAssignment")
    public AccountVO {
        redDots = redDots == null ? null : List.copyOf(redDots);
    }

    /**
     * 三类红点。别人主页为空。
     */
    @Override
    public List<RedDotVO> redDots() {
        return redDots == null ? null : List.copyOf(redDots);
    }
}
