package com.voice.app.module.room.facade;

import com.voice.app.context.RoomContext;
import com.voice.app.module.room.model.request.RemoveRoomPasswordDTO;
import com.voice.app.module.room.model.request.SetRoomPasswordDTO;
import com.voice.room.service.RoomPasswordService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 房间密码管理，从已确认的房间会话绑定操作人和目标房间。
 *
 * @author scx
 */
@Service
public class RoomPasswordFacade {
    /** 复核房间管理权限并更新准入规则。 */
    @Resource
    private RoomPasswordService passwordService;

    /** 由已确认的会话指定房间和操作人。 */
    public void setPassword(SetRoomPasswordDTO request) {
        passwordService.setPassword(RoomContext.requireOperator(request.roomNo()), request.password());
    }

    /** 取消密码时复核客户端可选的房间号。 */
    public void removePassword(RemoveRoomPasswordDTO request) {
        passwordService.removePassword(RoomContext.requireOperator(request.roomNo()));
    }
}
