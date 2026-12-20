package com.voice.app.module.room.model.request;

import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import com.voice.common.bean.AbstractObject;

/**
 * 房间资料全量更新。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RoomInfoDTO extends AbstractObject {
    /** 当前房间号。 */
    private @NotBlank @Pattern(regexp = "[0-9]{7}") String roomNo;
    /** 房间名称。 */
    private @NotBlank String roomName;
    /** 封面对象键。 */
    private @NotBlank String coverKey;
    /** 简介，空值清除。 */
    private String introduction;
    /** 公告，空值清除。 */
    private String announcement;
}
