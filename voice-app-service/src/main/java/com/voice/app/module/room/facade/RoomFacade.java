package com.voice.app.module.room.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.context.RoomContext;
import com.voice.app.module.room.assembler.RoomAssembler;
import com.voice.app.module.room.model.request.CreateRoomDTO;
import com.voice.app.module.room.model.request.DissolveRoomDTO;
import com.voice.app.module.room.model.request.RoomBrowseQuery;
import com.voice.app.module.room.model.request.RoomTrackQuery;
import com.voice.app.module.room.model.response.RoomDetailVO;
import com.voice.app.module.room.model.response.RoomListVO;
import com.voice.app.module.room.model.response.RoomMineVO;
import com.voice.app.module.room.model.response.RoomVO;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.model.command.CreateRoomCommand;
import com.voice.room.service.RoomDissolveService;
import com.voice.room.service.RoomService;
import com.voice.user.enums.AccountStatus;
import com.voice.user.enums.AccountType;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 房间创建、浏览与解散，绑定登录人和房间会话。
 *
 * @author scx
 */
@Service
public class RoomFacade {
    /** 房间规则。 */
    @Resource
    private RoomService rooms;
    /** 房主申请解散。 */
    @Resource
    private RoomDissolveService dissolutions;
    /** 对象键拼公开地址。 */
    @Resource
    private MediaStorageService storage;

    /**
     * 创建房间。房主取登录上下文。封面提交后打开审核。
     *
     * @param request 名称、封面、可选背景和简介
     * @return 新建的房间号
     */
    @Transactional
    public RoomVO create(CreateRoomDTO request) {
        // 保留内部空请求交由 Core 校验的约定，客户端不能指定房主或代建权限。
        CreateRoomCommand command = request == null ? new CreateRoomCommand() : request.clone(CreateRoomCommand.class);
        command.setOwnerUserId(LoginContext.requireUserId());
        return RoomAssembler.room(rooms.create(command));
    }

    /** 当前账号可在房外查询建房资格，创建时仍由 Core 在事务内复核。 */
    public RoomMineVO mine() {
        var account = LoginContext.require();
        var ownership = rooms.mine(account.getUserId());
        // 游客也能查询，只有资料完整的正式账号才展示首次建房入口。
        boolean canCreate = !ownership.hasCreated() && AccountType.REGULAR.matches(account.getAccountType())
                && AccountStatus.NORMAL.matches(account.getStatus()) && StringUtils.hasText(account.getCountryCode());
        return RoomAssembler.mine(canCreate, ownership.room(), storage::publicUrl);
    }

    /** 按被浏览用户号查询跳转目标，不改变访问者的在房状态。 */
    public RoomVO track(RoomTrackQuery query) {
        return RoomAssembler.track(rooms.track(LoginContext.requireUserId(), query.userId()));
    }

    /** 查询房间公开资料，不申请进房会话。 */
    public RoomDetailVO detail(String roomNo) {
        // 路径参数按原字符串校验，避免数字转换丢失前导零。
        if (roomNo == null || !roomNo.matches("[0-9]{7}")) {
            throw new BizException(ErrorCode.BAD_REQUEST, "房间号必须为七位数字");
        }
        return RoomAssembler.detail(rooms.detail(roomNo, LoginContext.requireUserId()), storage::publicUrl);
    }

    /**
     * 首页和发现页按用户选择筛选房间。
     *
     * @param query 可选国家二位代码、游标和条数
     * @return 一页
     */
    public RoomListVO list(RoomBrowseQuery query) {
        // 直接传递本次筛选条件，不能用登录账号的国家覆盖“全部”。
        var condition = RoomAssembler.listQuery(query);
        condition.setViewerUserId(LoginContext.currentUserId());
        return RoomAssembler.list(rooms.list(condition), storage::publicUrl);
    }

    /** 随机在线房间与首页共用图片地址及分页字段。 */
    public RoomListVO online(CursorParam query) {
        var condition = RoomAssembler.listQuery(query);
        condition.setViewerUserId(LoginContext.currentUserId());
        return RoomAssembler.list(rooms.online(condition), storage::publicUrl);
    }

    /**
     * 房主提交不可撤回的解散申请，等待运营审核或到期处理。
     *
     * @param request 7 位房间号
     */
    public void dissolve(DissolveRoomDTO request) {
        // 请求房间号只用于确认目标，操作人和房间均取自已验证的会话。
        dissolutions.apply(RoomContext.requireOperator(request.roomNo()));
    }
}
