package com.voice.app.module.room.facade;

import com.voice.app.module.user.facade.AvatarUrls;

import com.voice.app.context.LoginContext;
import com.voice.app.module.room.assembler.RoomAssembler;
import com.voice.app.module.room.model.request.FollowRoomDTO;
import com.voice.app.module.room.model.request.RoomFollowerQuery;
import com.voice.app.module.room.model.response.RoomFollowerListVO;
import com.voice.app.module.room.model.response.RoomListVO;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.service.RoomFollowService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 绑定关注操作的登录用户，转换房间与关注人列表。
 *
 * @author scx
 */
@Service
public class RoomFollowFacade {
    /** 房间关注。 */
    @Resource
    private RoomFollowService follows;
    /** 对象键拼公开地址。 */
    @Resource
    private MediaStorageService storage;
    /** 按当前查看人批量选择头像地址。 */
    @Resource
    private AvatarUrls avatars;

    /**
     * 关注一间未解散的房间。已关注仍成功。
     *
     * @param request 7 位房间号
     */
    public void follow(FollowRoomDTO request) {
        // 已关注仍成功的判断在 Core。房间号缺失时原样交过去，由它拒绝。
        follows.follow(LoginContext.requireUserId(), request == null ? null : request.roomNo());
    }

    /**
     * 取消关注。没有关注过也成功。
     *
     * @param request 7 位房间号
     */
    public void unfollow(FollowRoomDTO request) {
        // 没关注过也成功的判断在 Core。房间号缺失时原样交过去，由它拒绝。
        follows.unfollow(LoginContext.requireUserId(), request == null ? null : request.roomNo());
    }

    /**
     * 我关注的未解散房间。
     *
     * @param query 游标和条数
     * @return 一页
     */
    public RoomListVO following(CursorParam query) {
        return RoomAssembler.list(follows.listFollowing(LoginContext.requireUserId(), RoomAssembler.listQuery(query)),
                storage::publicUrl);
    }

    /**
     * 某间未解散房间的关注人。
     *
     * @param query 房间号、游标和条数
     * @return 一页
     */
    public RoomFollowerListVO followers(RoomFollowerQuery query) {
        // 房间号缺失留给 Core。分页空值在 listQuery 里保持默认。
        var condition = RoomAssembler.listQuery(query);
        condition.setViewerUserId(LoginContext.requireUserId());
        var page = follows.listFollowers(query.getRoomNo(), condition);
        return RoomAssembler.followers(page, avatars.forPage(page.items(), row -> row.getUserId(), row -> row.getAvatarKey()));
    }
}
