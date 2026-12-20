package com.voice.app.module.room.model.request;

import com.voice.common.bean.AbstractObject;
import lombok.Data;
import lombok.EqualsAndHashCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 创建房间。封面必填。背景从图库选。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "创建房间")
public class CreateRoomDTO extends AbstractObject {
    /** 房间名称。 */
    @NotBlank
    @Schema(description = "房间名称。4到30个字符，支持 Emoji。屏蔽词会换成 **", example = "Night Talk", requiredMode = Schema.RequiredMode.REQUIRED)
    private String roomName;
    /** 封面对象键。 */
    @NotBlank
    @Schema(description = "封面对象键。使用上传接口 scene=ROOM_COVER 返回的 objectKey", requiredMode = Schema.RequiredMode.REQUIRED)
    private String coverKey;
    /** 背景图对象键。 */
    @Schema(description = "背景图对象键。从 POST /room/backgrounds 里选。空表示客户端用默认图")
    private String backgroundKey;
    /** 简介。 */
    @Schema(description = "简介。可空，去掉首尾空格后最多 200 个字符，屏蔽词会换成 **")
    private String introduction;
    /** 房间公告，可空，最多三百字符。 */
    private String announcement;
}
