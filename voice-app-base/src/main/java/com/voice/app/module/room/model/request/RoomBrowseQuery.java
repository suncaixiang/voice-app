package com.voice.app.module.room.model.request;

import com.voice.app.module.user.model.request.CursorParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 首页和发现页的房间筛选条件。未选择国家时查看全部房间。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "首页和发现页房间列表")
public class RoomBrowseQuery extends CursorParam {
    /** 用户主动选择的国家二位代码，不从登录资料推断。 */
    @Schema(description = "可选。传国家列表的 alpha2，省略、null 或空白表示全部国家。切换国家时清空游标。", example = "SA")
    private String countryCode;
}
