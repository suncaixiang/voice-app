package com.voice.app.module.room.controller;

import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomSessionFacade;
import com.voice.app.module.room.model.request.JoinRoomDTO;
import com.voice.app.module.room.model.request.RoomSessionDTO;
import com.voice.app.module.room.model.response.RoomSessionVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 房间会话的创建、确认、查询和离开。
 *
 * @author scx
 */
@Tag(name = "房间成员")
@RestController
@RequestMapping("/room")
public class RoomSessionController {
    /** 客户端房间会话及名单。 */
    @Resource
    private RoomSessionFacade sessions;

    /**
     * 申请进房。连接声网成功后再确认。
     */
    @Operation(summary = "申请进房", description = "需要登录。roomNo 是 7 位房间号。密码房首次进入传4位数字字符串 password，房主和管理员免密。"
            + "返回 sessionId、roomRole、onlineCount、version 和听众凭证。切房会先退出旧房。"
            + "带 X-Room-Session-Id 续签。新进房不带该头，重试复用 X-Request-Id。资料未完成的游客可旁听；其他未完成资料返回 403。"
            + "被踢后冷却期间申请返回 40323 和 retryAfterSeconds。房间不存在或已解散返回 404。声网未配置返回繁忙。")
    @PostMapping("/join")
    public ApiResponse<RoomSessionVO> join(@Valid @RequestBody JoinRoomDTO request,
            @RequestHeader(value = RequireRoomSession.HEADER, required = false) String sessionId,
            @RequestHeader(value = RequestIds.HEADER, required = false) String requestId) {
        return ApiResponse.ok(sessions.join(request, sessionId, requestId), RequestIds.current());
    }

    /**
     * 确认当前会话并计入在线人数。
     */
    @Operation(summary = "确认进房", description = "需要登录。连接声网成功后 30 秒内提交 roomNo，房间会话放在 X-Room-Session-Id 请求头。"
            + "连接失败时调离开接口取消。会话已失效返回 40312，被踢冷却期间返回 40323 和 retryAfterSeconds。")
    @PostMapping("/join/confirm")
    public ApiResponse<RoomSessionVO> confirm(@Valid @RequestBody RoomSessionDTO request,
            @Parameter(required = true, description = "本次进房返回的会话编号")
            @RequestHeader(value = RequireRoomSession.HEADER, required = false) String sessionId) {
        return ApiResponse.ok(sessions.confirm(request, sessionId), RequestIds.current());
    }

    /**
     * 退出指定会话。重复退出无副作用。
     */
    @Operation(summary = "离开房间", description = "需要登录。提交 roomNo，房间会话放在 X-Room-Session-Id 请求头。过期请求无副作用。")
    @PostMapping("/leave")
    public ApiResponse<Void> leave(@Valid @RequestBody RoomSessionDTO request,
            @Parameter(required = true, description = "本次进房返回的会话编号")
            @RequestHeader(value = RequireRoomSession.HEADER, required = false) String sessionId) {
        sessions.leave(request, sessionId);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 查询当前登录会话已确认的房间。
     */
    @Operation(summary = "当前所在房间", description = "需要登录。返回本登录会话已确认的房间，没有则为空。"
            + "不返回听众凭证。")
    @GetMapping("/current")
    public ApiResponse<RoomSessionVO> current() {
        return ApiResponse.ok(sessions.current(), RequestIds.current());
    }
}
