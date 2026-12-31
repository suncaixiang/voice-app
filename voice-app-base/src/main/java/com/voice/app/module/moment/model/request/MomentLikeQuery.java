package com.voice.app.module.moment.model.request;

import com.voice.app.module.user.model.request.CursorParam;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 按动态查询点赞用户的游标分页条件。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "动态点赞用户分页")
public class MomentLikeQuery extends CursorParam {
    /** 要查看点赞名单的动态主键。 */
    @NotNull
    @Positive
    @Schema(description = "动态主键", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long momentId;
}
