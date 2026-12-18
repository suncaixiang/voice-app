package com.voice.app.module.room.facade;

import com.voice.app.context.RoomContext;
import com.voice.app.module.room.assembler.RoomMemberAssembler;
import com.voice.app.module.room.model.request.RoomAdminDTO;
import com.voice.app.module.room.model.request.RoomAdminListDTO;
import com.voice.app.module.room.model.response.RoomMemberListVO;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.service.RoomAdminService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 绑定房间管理员操作的会话，转换管理员名单。
 *
 * @author scx
 */
@Service
public class RoomAdminFacade {
    /** 管理员名单和任免。 */
    @Resource
    private RoomAdminService adminService;
    /** 对象键拼公开地址。 */
    @Resource
    private MediaStorageService storage;

    /**
     * 房间全部管理员。含离线。
     *
     * @param request 可选的旧版房间号校验参数
     * @return 管理员名单
     */
    public RoomMemberListVO admins(RoomAdminListDTO request) {
        RoomContext context = RoomContext.require(request == null ? null : request.roomNo());
        return RoomMemberAssembler.list(
                adminService.admins(context.getRoomNo()),
                storage::publicUrl);
    }

    /**
     * 房主添加在线正式账号为管理员。
     *
     * @param request 目标用户号
     */
    public void addAdmin(RoomAdminDTO request) {
        // 操作人取自已校验的房间上下文，客户端只能指定目标用户和房间。
        adminService.addAdmin(RoomContext.requireOperator(request.roomNo()), request.userId());
    }

    /**
     * 房主取消管理员。目标离线仍可取消。
     *
     * @param request 目标用户号
     */
    public void removeAdmin(RoomAdminDTO request) {
        // 只要求操作人仍在本房，允许撤销已离房管理员的权限。
        adminService.removeAdmin(RoomContext.requireOperator(request.roomNo()), request.userId());
    }
}
