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
    /** 换图时传新对象键。不传保留当前提交，首次设置封面必填。 */
    private String coverKey;
    /** 简介，空值清除。 */
    private String introduction;
    /** 公告，空值清除。 */
    private String announcement;
}
