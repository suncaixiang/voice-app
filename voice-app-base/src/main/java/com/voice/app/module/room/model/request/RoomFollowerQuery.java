package com.voice.app.module.room.model.request;

import com.voice.app.module.user.model.request.CursorParam;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 房间关注人名单的游标分页。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "房间关注人分页")
public class RoomFollowerQuery extends CursorParam {
    /** 7 位房间号。 */
    @NotBlank
    @Schema(description = "7 位房间号", example = "4829173", requiredMode = Schema.RequiredMode.REQUIRED)
    private String roomNo;
}
