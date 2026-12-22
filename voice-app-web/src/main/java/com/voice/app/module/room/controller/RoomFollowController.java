package com.voice.app.module.room.controller;

import com.voice.app.module.auth.RequireRegularAccount;
import com.voice.app.module.room.facade.RoomFollowFacade;
import com.voice.app.module.room.model.request.FollowRoomDTO;
import com.voice.app.module.room.model.request.RoomFollowerQuery;
import com.voice.app.module.room.model.response.RoomFollowerListVO;
import com.voice.app.module.room.model.response.RoomListVO;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 房间关注、取关和双向名单查询。
 *
 * @author scx
 */
@Tag(name = "房间关注")
@RestController
@RequestMapping("/room")
public class RoomFollowController {
    /** 房间关注业务入口。 */
    @Resource
    private RoomFollowFacade follows;

    /**
     * 关注房间。已关注仍成功。允许关注自己的房间。
     */
    @RequireRegularAccount
    @Operation(summary = "关注房间", description = "仅限正式账号，游客返回 40316。roomNo 是 7 位房间号。已关注仍成功。允许关注自己的房间。"
            + "资料未完成返回 40310。已封禁返回 40301。房间不存在或已解散返回 40400。")
    @PostMapping("/follow")
    public ApiResponse<Void> follow(@Valid @RequestBody FollowRoomDTO request) {
        follows.follow(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 取消关注。没有关注过也成功。已解散仍删边。
     */
    @RequireRegularAccount
    @Operation(summary = "取消关注房间", description = "仅限正式账号，游客返回 40316。没有关注过也成功。房间不存在或已解散仍成功。")
    @PostMapping("/unfollow")
    public ApiResponse<Void> unfollow(@Valid @RequestBody FollowRoomDTO request) {
        follows.unfollow(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 我关注的未解散房间。按关注时间倒序。
     */
    @Operation(summary = "我关注的房间", description = "需要登录。请求体只有 cursor 和 size。首页不传 cursor。size 缺省 20，最大 50。"
            + "按关注时间倒序，只返回未解散的房间。封面、国旗和在线人数与首页规则一致，每间房最多返回 9 张公开头像。")
    @PostMapping("/following")
    public ApiResponse<RoomListVO> following(@Valid @RequestBody CursorParam query) {
        return ApiResponse.ok(follows.following(query), RequestIds.current());
    }

    /**
     * 某间未解散房间的关注人。按关注时间倒序。
     */
    @Operation(summary = "房间关注人", description = "需要登录。请求体含 roomNo、cursor、size。roomNo 必填。只返回未注销账号。"
            + "不带回在线和关注关系。房间不存在或已解散返回 40400。")
    @PostMapping("/followers")
    public ApiResponse<RoomFollowerListVO> followers(@Valid @RequestBody RoomFollowerQuery query) {
        return ApiResponse.ok(follows.followers(query), RequestIds.current());
    }
}
