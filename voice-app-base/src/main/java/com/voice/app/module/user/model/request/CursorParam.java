package com.voice.app.module.user.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.voice.common.bean.AbstractObject;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * App 游标分页。关注名单、房间列表和动态列表共用。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "游标分页")
public class CursorParam extends AbstractObject {
    /** 上一页游标。首页不传。 */
    @Schema(description = "上一页游标。首页不传")
    private String cursor;
    /** 每页条数。缺省 20，最大 50。 */
    @Schema(description = "每页条数。缺省 20，最大 50")
    private Integer size;
}
