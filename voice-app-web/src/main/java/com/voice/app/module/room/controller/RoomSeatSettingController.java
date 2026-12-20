package com.voice.app.module.room.controller;

import com.voice.app.module.room.model.request.RoomSeatCountDTO;
import com.voice.app.module.room.model.request.RoomSeatModeDTO;
import com.voice.app.module.room.model.request.RoomQueueModeDTO;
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
import com.voice.app.module.room.facade.RoomSeatSettingFacade;

/**
 * 房间麦位设置。
 *
 * @author scx
 */
@Tag(name = "房间麦位设置")
@RequireRoomSession
@RestController
@RequestMapping("/room")
public class RoomSeatSettingController {
    /** 房间麦位设置。 */
    @Resource
    private RoomSeatSettingFacade facade;

    /** 修改麦位数量。 */
    @Operation(summary = "修改麦位数量", description = "仅限当前房间的房主和管理员")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/seat/count/update")
    public ApiResponse<Void> updateSeatCount(@Valid @RequestBody RoomSeatCountDTO request) {
        facade.updateSeatCount(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 修改上麦方式。 */
    @Operation(summary = "修改上麦方式", description = "仅限当前房间的房主和管理员")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/seat/mode/update")
    public ApiResponse<Void> updateSeatMode(@Valid @RequestBody RoomSeatModeDTO request) {
        facade.updateSeatMode(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 修改排麦方式。 */
    @Operation(summary = "修改排麦方式", description = "仅限当前房间的房主和管理员")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/queue/mode/update")
    public ApiResponse<Void> updateQueueMode(@Valid @RequestBody RoomQueueModeDTO request) {
        facade.updateQueueMode(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
