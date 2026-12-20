package com.voice.app.module.room.model.request;

import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import com.voice.common.bean.AbstractObject;

/**
 * 房间黑名单操作。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RoomBlacklistDTO extends AbstractObject {
    /** 当前房间号。 */
    private @NotBlank @Pattern(regexp = "[0-9]{7}") String roomNo;
    /** 被操作用户号。 */
    private @NotBlank @Pattern(regexp = "[0-9]{8}") String userId;
}
