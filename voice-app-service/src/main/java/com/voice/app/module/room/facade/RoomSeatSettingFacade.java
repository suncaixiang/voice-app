package com.voice.app.module.room.facade;

import com.voice.app.module.room.model.request.RoomSeatCountDTO;
import com.voice.app.module.room.model.request.RoomSeatModeDTO;
import com.voice.app.module.room.model.request.RoomQueueModeDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import com.voice.app.context.RoomContext;
import com.voice.room.service.RoomSeatSettingService;

/**
 * 房间麦位设置。
 *
 * @author scx
 */
@Service
public class RoomSeatSettingFacade {
    /** 房间麦位设置。 */
    @Resource
    private RoomSeatSettingService service;

    /** 修改麦位数量。 */
    public void updateSeatCount(RoomSeatCountDTO request) {
        service.updateSeatCount(RoomContext.requireOperator(request.getRoomNo()), request.getSeatCount());
    }

    /** 修改上麦方式。 */
    public void updateSeatMode(RoomSeatModeDTO request) {
        service.updateSeatMode(RoomContext.requireOperator(request.getRoomNo()), request.getSeatMode());
    }

    /** 修改排麦方式。 */
    public void updateQueueMode(RoomQueueModeDTO request) {
        service.updateQueueMode(RoomContext.requireOperator(request.getRoomNo()), request.getQueueMode());
    }
}
