package com.voice.app.module.room.controller;

import com.voice.app.module.auth.RequireRegularAccount;
import com.voice.app.module.room.RequireRoomSession;
import com.voice.app.module.room.facade.RoomFacade;
import com.voice.app.module.room.model.request.CreateRoomDTO;
import com.voice.app.module.room.model.request.DissolveRoomDTO;
import com.voice.app.module.room.model.request.RoomBrowseQuery;
import com.voice.app.module.room.model.request.RoomTrackQuery;
import com.voice.app.module.room.model.response.RoomDetailVO;
import com.voice.app.module.room.model.response.RoomListVO;
import com.voice.app.module.room.model.response.RoomMineVO;
import com.voice.app.module.room.model.response.RoomVO;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import com.voice.room.enums.RoomRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 客户端房间创建、浏览、在线列表和解散。
 *
 * @author scx
 */
@Tag(name = "房间")
@RestController
@RequestMapping("/room")
public class RoomController {
    /** 房间业务入口。 */
    @Resource
    private RoomFacade rooms;

    /**
     * 创建房间。一人一间，解散后也不能再创建。
     */
    @RequireRegularAccount
    @Operation(summary = "创建房间", description = "仅限正式账号，游客返回 40316。资料未完成返回 40310。已经创建过房间（含已解散）返回 40903。"
            + "封面必填，用上传接口 scene=ROOM_COVER 返回的 objectKey，成功仅返回 roomNo。"
            + "backgroundKey 从图库接口选取，可空。默认公开，麦位数、上麦方式和排麦模式由房间设置决定，国家沿用房主资料。")
    @PostMapping("/create")
    public ApiResponse<RoomVO> create(@Valid @RequestBody CreateRoomDTO request) {
        return ApiResponse.ok(rooms.create(request), RequestIds.current());
    }

    /** 查询登录人名下的房间，房主身份由登录上下文确定。 */
    @Operation(summary = "我的房间", description = "登录即可查询，无请求体，无需进房。名下有效房间返回房主详情，已解散的房间不展示且不可再建。"
            + "只有符合建房条件且从未建房的正式账号才返回 canCreate=true。")
    @PostMapping("/mine")
    public ApiResponse<RoomMineVO> mine() {
        return ApiResponse.ok(rooms.mine(), RequestIds.current());
    }

    /** 个人主页点击 Track 时查询对方的目标房间，进房仍需单独申请。 */
    @Operation(summary = "个人主页 Track 查询房间", description = "登录即可查询，游客可用。优先返回对方当前所在房间，其次返回对方名下未解散的房间。"
            + "都没有时成功返回 data=null。目标用户不存在或已注销返回 40400。")
    @PostMapping("/track")
    public ApiResponse<RoomVO> track(@Valid @RequestBody RoomTrackQuery query) {
        return ApiResponse.ok(rooms.track(query), RequestIds.current());
    }

    /** 登录后可在进房前查询房间资料。 */
    @Operation(summary = "房间详情", description = "路径传七位房间号，无请求体，无需进房。仅房主可见解散申请状态。房间不存在或已解散返回 40400。")
    @PostMapping("/detail/{roomNo}")
    public ApiResponse<RoomDetailVO> detail(@PathVariable("roomNo") String roomNo) {
        return ApiResponse.ok(rooms.detail(roomNo), RequestIds.current());
    }

    /**
     * 首页和发现页共用。仅在用户选择国家后筛选，保留空房。
     */
    @Operation(summary = "首页和发现页房间列表", description = "登录即可查看，无需进房。首页不传 cursor。size 缺省 20，最大 50。"
            + "countryCode 传国家列表的 alpha2，不传或空白时查询全部国家。翻页沿用所选国家，切换时清空游标。"
            + "按创建顺序从新到旧，保留空房。每间房返回所属国家国旗、在线人数和最多 9 张公开头像，供客户端轮播。"
            + "只返回未解散的房间。封面成功仅返回 roomNo。背景未选时 backgroundUrl 为空。")
    @PostMapping("/list")
    public ApiResponse<RoomListVO> list(@Valid @RequestBody RoomBrowseQuery query) {
        return ApiResponse.ok(rooms.list(query), RequestIds.current());
    }

    /** 随机展示有人在房的房间，查看列表不要求已进房。 */
    @Operation(summary = "随机在线房间列表", description = "需要登录。至少一名成员已确认进房且心跳有效，房主单独在房也展示。"
            + "首屏和刷新不传 cursor，每次重新随机。翻页原样传回 nextCursor。size 缺省 20，最大 50。卡片字段与房间列表相同。")
    @PostMapping("/online")
    public ApiResponse<RoomListVO> online(@Valid @RequestBody CursorParam query) {
        return ApiResponse.ok(rooms.online(query), RequestIds.current());
    }

    /**
     * 申请解散自己的房间，提交后保留在房会话。
     */
    @Operation(summary = "申请解散房间", description = "仅限已进房的房主。申请不可撤回，重复申请返回 40900。审核通过或满48小时未处理才解散。")
    @RequireRoomSession(roles = RoomRole.OWNER, allowGuest = false)
    @PostMapping("/dissolve")
    public ApiResponse<Void> dissolve(@Valid @RequestBody DissolveRoomDTO request) {
        rooms.dissolve(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
