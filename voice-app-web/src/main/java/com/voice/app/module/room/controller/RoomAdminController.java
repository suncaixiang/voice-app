package com.voice.app.module.room.controller;

import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomAdminFacade;
import com.voice.app.module.room.model.request.RoomAdminDTO;
import com.voice.app.module.room.model.request.RoomAdminListDTO;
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
 * 查询管理员名单，房主可添加或取消管理员。
 *
 * @author scx
 */
@Tag(name = "房间管理员")
@RequireRoomSession
@RestController
@RequestMapping("/room")
public class RoomAdminController {
    /** 房间管理员管理。 */
    @Resource
    private RoomAdminFacade adminFacade;

    /**
     * 房间全部管理员。含离线。
     */
    @Operation(summary = "房间管理员", description = "须已确认在房。无需请求体。返回全部管理员，含离线。"
            + "online 表示是否仍在本房。房间不存在或已解散返回 404。")
    @PostMapping("/admins")
    public ApiResponse<RoomMemberListVO> admins(@Valid @RequestBody(required = false) RoomAdminListDTO request) {
        return ApiResponse.ok(adminFacade.admins(request), RequestIds.current());
    }

    /**
     * 房主添加在线正式账号为管理员。
     */
    @Operation(summary = "添加管理员", description = "房主须已确认在房。目标须在房且为正常正式账号。"
            + "名额由房间设置控制，房主不占名额。已是管理员仍成功。不能添加自己。")
    @RequireRoomSession(roles = RoomRole.OWNER, allowGuest = false)
    @PostMapping("/admin/add")
    public ApiResponse<Void> addAdmin(@Valid @RequestBody RoomAdminDTO request) {
        adminFacade.addAdmin(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 房主取消管理员。
     */
    @Operation(summary = "取消管理员", description = "房主须已确认在房。目标离线仍可取消。"
            + "本来就不是管理员仍成功。")
    @RequireRoomSession(roles = RoomRole.OWNER, allowGuest = false)
    @PostMapping("/admin/remove")
    public ApiResponse<Void> removeAdmin(@Valid @RequestBody RoomAdminDTO request) {
        adminFacade.removeAdmin(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
