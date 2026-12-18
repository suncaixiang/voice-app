package com.voice.app.module.room.controller;

import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomMemberFacade;
import com.voice.app.module.room.model.request.RoomMemberQuery;
import com.voice.app.module.room.model.response.RoomMemberListVO;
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
 * 查询当前房间的在线成员名单。
 *
 * @author scx
 */
@Tag(name = "房间成员")
@RequireRoomSession
@RestController
@RequestMapping("/room")
public class RoomMemberController {
    /** 在线成员名单。 */
    @Resource
    private RoomMemberFacade members;

    /**
     * 在线成员名单。房主、管理员优先。
     */
    @Operation(summary = "房间成员", description = "须已确认在房。请求体含 cursor、size。"
            + "首页不传 cursor。size 缺省 20，最大 50。返回 items、nextCursor、version。"
            + "房主、管理员优先，同组按进房时间。房间不存在或已解散返回 404。")
    @PostMapping("/members")
    public ApiResponse<RoomMemberListVO> list(@Valid @RequestBody RoomMemberQuery query) {
        return ApiResponse.ok(members.list(query), RequestIds.current());
    }
}
