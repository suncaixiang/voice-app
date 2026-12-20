package com.voice.app.module.room.facade;

import com.voice.app.module.room.model.request.RoomInfoDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import com.voice.app.context.RoomContext;
import com.voice.room.service.RoomInfoService;
import com.voice.room.model.command.RoomInfoCommand;

/**
 * 房间资料。
 *
 * @author scx
 */
@Service
public class RoomInfoFacade {
    /** 房间资料。 */
    @Resource
    private RoomInfoService service;

    /** 全量保存房间资料。 */
    public void update(RoomInfoDTO request) {
        service.update(RoomContext.requireOperator(request.getRoomNo()), request.clone(RoomInfoCommand.class));
    }
}
