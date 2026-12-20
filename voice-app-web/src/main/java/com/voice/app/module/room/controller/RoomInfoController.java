package com.voice.app.module.room.controller;

import com.voice.app.module.room.model.request.RoomInfoDTO;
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
import com.voice.app.module.room.facade.RoomInfoFacade;

/**
 * 房间资料。
 *
 * @author scx
 */
@Tag(name = "房间资料")
@RequireRoomSession
@RestController
@RequestMapping("/room")
public class RoomInfoController {
    /** 房间资料。 */
    @Resource
    private RoomInfoFacade facade;

    /** 全量保存房间资料。 */
    @Operation(summary = "全量保存房间资料", description = "仅限当前房间的房主和管理员")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/info/update")
    public ApiResponse<Void> update(@Valid @RequestBody RoomInfoDTO request) {
        facade.update(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
