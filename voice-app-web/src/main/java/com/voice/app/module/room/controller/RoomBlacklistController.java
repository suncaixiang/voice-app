package com.voice.app.module.room.controller;

import com.voice.app.module.room.model.request.RoomBlacklistDTO;
import com.voice.app.module.room.model.request.RoomBlacklistListDTO;
import com.voice.common.api.PageResult;
import com.voice.app.module.room.model.response.RoomBlacklistVO;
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
import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomBlacklistFacade;

/**
 * 房间黑名单。
 *
 * @author scx
 */
@Tag(name = "房间黑名单")
@RequireRoomSession
@RestController
@RequestMapping("/room")
public class RoomBlacklistController {
    /** 房间黑名单。 */
    @Resource
    private RoomBlacklistFacade facade;

    /** 拉黑在房成员。 */
    @Operation(summary = "拉黑在房成员", description = "仅限当前房间的房主和管理员")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/blacklist/add")
    public ApiResponse<Void> add(@Valid @RequestBody RoomBlacklistDTO request) {
        facade.add(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 解除拉黑。 */
    @Operation(summary = "解除拉黑", description = "仅限当前房间的房主和管理员")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/blacklist/remove")
    public ApiResponse<Void> remove(@Valid @RequestBody RoomBlacklistDTO request) {
        facade.remove(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 分页查询黑名单。 */
    @Operation(summary = "分页查询黑名单", description = "仅限当前房间的房主和管理员")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/blacklist/list")
    public ApiResponse<PageResult<RoomBlacklistVO>> list(@Valid @RequestBody RoomBlacklistListDTO request) {
        return ApiResponse.ok(facade.list(request), RequestIds.current());
    }
}
