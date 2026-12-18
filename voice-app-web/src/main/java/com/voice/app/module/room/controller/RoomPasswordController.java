package com.voice.app.module.room.controller;

import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomPasswordFacade;
import com.voice.app.module.room.model.request.RemoveRoomPasswordDTO;
import com.voice.app.module.room.model.request.SetRoomPasswordDTO;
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
 * 房间密码管理，仅允许已确认在房的房主和管理员设置、修改或取消密码。
 *
 * @author scx
 */
@Tag(name = "房间密码")
@RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
@RestController
@RequestMapping("/room/password")
public class RoomPasswordController {
    /** 当前房间的密码管理。 */
    @Resource
    private RoomPasswordFacade passwords;

    /** 房主和管理员直接设置新密码，无需读取原密码。 */
    @Operation(summary = "设置或修改房间密码")
    @PostMapping("/set")
    public ApiResponse<Void> setPassword(@Valid @RequestBody SetRoomPasswordDTO request) {
        passwords.setPassword(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 恢复当前房间公开准入。 */
    @Operation(summary = "取消房间密码")
    @PostMapping("/remove")
    public ApiResponse<Void> removePassword(@Valid @RequestBody RemoveRoomPasswordDTO request) {
        passwords.removePassword(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
