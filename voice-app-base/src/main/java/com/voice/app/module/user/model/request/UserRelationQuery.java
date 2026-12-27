package com.voice.app.module.user.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 当前用户的关注、粉丝和好友名单查询。
 *
 * @author scx
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "本人关系名单查询")
public class UserRelationQuery extends CursorParam {
    /** 对方的用户号或昵称搜索词，纯数字也匹配昵称。 */
    @Schema(description = "用户号或昵称包含的关键词，未传或空白时不筛选", example = "1234")
    private String keyword;
}
