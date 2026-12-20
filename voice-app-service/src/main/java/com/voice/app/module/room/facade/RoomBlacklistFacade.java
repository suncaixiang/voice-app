package com.voice.app.module.room.facade;

import com.voice.app.module.room.model.request.RoomBlacklistDTO;
import com.voice.app.module.room.model.request.RoomBlacklistListDTO;
import com.voice.common.api.PageResult;
import com.voice.app.module.room.model.response.RoomBlacklistVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import com.voice.app.context.RoomContext;
import com.voice.room.service.RoomBlacklistService;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.app.module.room.assembler.RoomAssembler;

/**
 * 房间黑名单。
 *
 * @author scx
 */
@Service
public class RoomBlacklistFacade {
    /** 房间黑名单。 */
    @Resource
    private RoomBlacklistService service;
    /** 头像地址。 */
    @Resource
    private MediaStorageService storage;

    /** 拉黑在房成员。 */
    public void add(RoomBlacklistDTO request) {
        service.add(RoomContext.requireOperator(request.getRoomNo()), request.getUserId());
    }

    /** 解除拉黑。 */
    public void remove(RoomBlacklistDTO request) {
        service.remove(RoomContext.requireOperator(request.getRoomNo()), request.getUserId());
    }

    /** 分页查询黑名单。 */
    public PageResult<RoomBlacklistVO> list(RoomBlacklistListDTO request) {
        return RoomAssembler.blacklist(service.list(RoomContext.requireOperator(request.roomNo()), request.cursor(), request.size()), storage::publicUrl);
    }
}
