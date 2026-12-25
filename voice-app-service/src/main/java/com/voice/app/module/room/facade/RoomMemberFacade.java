package com.voice.app.module.room.facade;

import com.voice.app.module.user.facade.AvatarUrls;

import com.voice.app.context.RoomContext;
import com.voice.app.module.room.assembler.RoomMemberAssembler;
import com.voice.app.module.room.model.request.RoomMemberQuery;
import com.voice.app.module.room.model.response.RoomMemberListVO;
import com.voice.room.service.RoomMemberService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 根据当前房间会话查询在线成员并转换头像地址。
 *
 * @author scx
 */
@Service
public class RoomMemberFacade {
    /** 房间成员业务。 */
    @Resource
    private RoomMemberService members;
    /** 批量装配当前查看人可见的头像。 */
    @Resource
    private AvatarUrls avatars;

    /**
     * 在线成员名单。
     *
     * @param query 游标和条数
     * @return 一页
     */
    public RoomMemberListVO list(RoomMemberQuery query) {
        RoomContext context = RoomContext.require(query.getRoomNo());
        var page = members.list(context.getRoomNo(), query.getCursor(), query.getSize());
        return RoomMemberAssembler.list(page, avatars.forPage(page.items(), row -> row.userId(), row -> row.avatarKey()));
    }
}
