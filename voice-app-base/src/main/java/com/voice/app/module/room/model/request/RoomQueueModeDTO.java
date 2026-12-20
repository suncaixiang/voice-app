package com.voice.app.module.room.model.request;

import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import com.voice.common.bean.AbstractObject;

/**
 * 排麦方式。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RoomQueueModeDTO extends AbstractObject {
    /** 当前房间号。 */
    private @NotBlank @Pattern(regexp = "[0-9]{7}") String roomNo;
    /** AUTO 或 MANUAL。 */
    private @NotBlank String queueMode;
}
