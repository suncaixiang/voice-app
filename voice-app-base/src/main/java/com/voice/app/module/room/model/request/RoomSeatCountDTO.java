package com.voice.app.module.room.model.request;

import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import com.voice.common.bean.AbstractObject;

/**
 * 麦位数量。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RoomSeatCountDTO extends AbstractObject {
    /** 当前房间号。 */
    private @NotBlank @Pattern(regexp = "[0-9]{7}") String roomNo;
    /** 麦位数量。 */
    @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = RoomIntegerReader.class)
    private @jakarta.validation.constraints.NotNull Integer seatCount;
}
