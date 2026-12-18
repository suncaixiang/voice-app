package com.voice.app.module.config.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 客户端看到的启用国家。
 *
 * @author scx
 */
@Schema(description = "国家配置")
public record CountryVO(
        /** 主键。 */
        @Schema(description = "主键")
        Long id,
        /** 国家/地区名称。 */
        @Schema(description = "国家/地区名称")
        String name,
        /** 二位代码。完善资料时传这个值。 */
        @Schema(description = "二位代码。完善资料时传这个值", example = "SA")
        String alpha2,
        /** 三位代码。 */
        @Schema(description = "三位代码", example = "SAU")
        String alpha3,
        /** 数字代码，保留前导零。 */
        @Schema(description = "数字代码，保留前导零", example = "682")
        String numericCode,
        /** 电话区号，不含加号。 */
        @Schema(description = "电话区号，不含加号", example = "966")
        String dialCode,
        /** 旗帜图片的公开地址。 */
        @Schema(description = "旗帜图片的公开地址")
        String flagUrl,
        /** 排序，小的在前。 */
        @Schema(description = "排序，小的在前")
        Integer sort
) {
}
