package com.voice.app.module.room.model.request;

import com.voice.app.module.user.model.request.CursorParam;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 房间在线成员名单的游标分页。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "房间成员分页")
public class RoomMemberQuery extends CursorParam {
    /** 兼容旧客户端，仅用于核对会话，不参与选房。 */
    @Pattern(regexp = "[0-9]{7}")
    @Schema(hidden = true)
    private String roomNo;
}
