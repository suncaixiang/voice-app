package com.voice.app.module.room.model.request;

import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import com.voice.common.bean.AbstractObject;

/**
 * 上麦方式。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RoomSeatModeDTO extends AbstractObject {
    /** 当前房间号。 */
    private @NotBlank @Pattern(regexp = "[0-9]{7}") String roomNo;
    /** FREE 或 QUEUE。 */
    private @NotBlank String seatMode;
}
