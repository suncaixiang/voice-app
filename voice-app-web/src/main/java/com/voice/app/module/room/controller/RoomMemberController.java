package com.voice.app.module.room.controller;

import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomMemberFacade;
import com.voice.app.module.room.model.request.RoomKickDTO;
import com.voice.app.module.room.model.request.RoomMemberQuery;
import com.voice.app.module.room.model.response.RoomMemberListVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import com.voice.room.enums.RoomRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 查询和管理当前房间的在线成员。
 *
 * @author scx
 */
@Tag(name = "房间成员")
@RequireRoomSession
@RestController
@RequestMapping("/room")
public class RoomMemberController {
    /** 在线成员查询与管理。 */
    @Resource
    private RoomMemberFacade members;

    /** 踢出已确认在本房的成员，不改变其角色。 */
    @Operation(summary = "踢出房间", description = "房主可踢出其他成员，管理员仅可踢出普通成员和游客。"
            + "前三次分别冷却最多 3 分钟、30 分钟、3 小时，第四次起当天禁止进入。UTC+3 零点清零次数并解除所有踢出限制。")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/kick")
    public ApiResponse<Void> kick(@Valid @RequestBody RoomKickDTO request) {
        members.kick(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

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
