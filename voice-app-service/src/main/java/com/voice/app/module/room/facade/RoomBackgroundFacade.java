package com.voice.app.module.room.facade;

import com.voice.app.context.RoomContext;
import com.voice.app.module.room.assembler.RoomAssembler;
import com.voice.app.module.room.model.request.SetRoomBackgroundDTO;
import com.voice.app.module.room.model.response.RoomBackgroundVO;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.service.RoomBackgroundService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 查询房间背景图库，绑定更换背景图所需的房间会话。
 *
 * @author scx
 */
@Service
public class RoomBackgroundFacade {
    /** 背景图库和房间背景设置。 */
    @Resource
    private RoomBackgroundService backgroundService;
    /** 对象键拼公开地址。 */
    @Resource
    private MediaStorageService storage;

    /**
     * 启用中的背景图。建房和换图时提交 objectKey。
     *
     * @return 图库
     */
    public List<RoomBackgroundVO> backgrounds() {
        return RoomAssembler.backgrounds(backgroundService.listEnabledBackgrounds(), storage::publicUrl);
    }

    /** 由已确认的会话确定房间和操作人，防止旧页面跨房换图。 */
    public void setBackground(SetRoomBackgroundDTO request) {
        backgroundService.setBackground(RoomContext.requireOperator(request.roomNo()), request.backgroundKey());
    }
}
