package com.voice.app.module.room.controller;

import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomBackgroundFacade;
import com.voice.app.module.room.model.request.SetRoomBackgroundDTO;
import com.voice.app.module.room.model.response.RoomBackgroundVO;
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

import java.util.List;

/**
 * 查询可选背景图库，供房主和管理员更换当前房间的背景。
 *
 * @author scx
 */
@Tag(name = "房间背景图")
@RestController
@RequestMapping("/room")
public class RoomBackgroundController {
    /** 房间背景图业务入口。 */
    @Resource
    private RoomBackgroundFacade backgroundFacade;

    /**
     * 启用中的房间背景。建房和换图时提交 objectKey。
     */
    @Operation(summary = "房间背景", description = "需要登录。只返回启用中的图，按排序从小到大。建房和换图时将 objectKey 作为 backgroundKey 提交。")
    @PostMapping("/backgrounds")
    public ApiResponse<List<RoomBackgroundVO>> backgrounds() {
        return ApiResponse.ok(backgroundFacade.backgrounds(), RequestIds.current());
    }

    /** 仅允许已确认在房的房主和管理员从图库更换背景图。 */
    @Operation(summary = "更换房间背景图", description = "房主和管理员可将当前房间的背景更换为图库中已启用的图片。")
    @RequireRoomSession(roles = {RoomRole.OWNER, RoomRole.ADMIN}, allowGuest = false)
    @PostMapping("/background/set")
    public ApiResponse<Void> setBackground(@Valid @RequestBody SetRoomBackgroundDTO request) {
        backgroundFacade.setBackground(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
