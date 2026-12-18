package com.voice.app.module.user.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 普通用户完善资料。头像、背景图和国家可以不传。
 *
 * @author scx
 */
@Schema(description = "完善资料请求")
public record CompleteProfileDTO(
        /** 昵称。去掉首尾空格后按字素计 4 到 30 个。 */
        @NotBlank
        @Schema(description = "昵称。去掉首尾空格后按字素计 4 到 30 个，可以使用表情", example = "Nora", requiredMode = Schema.RequiredMode.REQUIRED)
        String nickname,
        /** 简介。不传则保留，传空字符串则清掉。屏蔽词会换成 **。 */
        @Schema(description = "简介。不传则保留，传空字符串则清掉。去掉首尾空格后最多 200 个字符，屏蔽词会换成 **", example = "Hello")
        String introduction,
        /** 头像对象键。不传则保留，传空字符串则清掉。 */
        @Schema(description = "头像对象键。使用上传接口返回的 objectKey。不传则保留，传空字符串则清掉", example = "avatar/20261207/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg")
        String avatarKey,
        /** 背景图对象键。不传则保留，传空字符串则清掉。 */
        @Schema(description = "背景图对象键。使用上传接口返回的 objectKey。不传则保留，传空字符串则清掉", example = "background/20261207/aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.jpg")
        String backgroundKey,
        /** 性别。没有默认值。 */
        @NotBlank
        @Schema(description = "性别。没有默认值", allowableValues = {"MALE", "FEMALE", "UNDISCLOSED"}, example = "FEMALE", requiredMode = Schema.RequiredMode.REQUIRED)
        String gender,
        /** 出生日期，格式 yyyy-MM-dd。按 GMT+3 计算是否满 18 岁。 */
        @NotBlank
        @Schema(description = "出生日期，格式 yyyy-MM-dd，按 UTC+3 计算是否满 18 岁", example = "2000-01-15", requiredMode = Schema.RequiredMode.REQUIRED)
        String birthDate,
        /** 国家代码。不传则保留原来的值。 */
        @Schema(description = "国家代码，2 到 8 位字母。不传则保留原来的值", example = "SA")
        String countryCode
) {
}
