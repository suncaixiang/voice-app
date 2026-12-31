package com.voice.app.module.room.assembler;

import com.voice.room.model.view.RoomBlacklistView;
import com.voice.app.module.room.model.response.RoomBlacklistVO;
import com.voice.app.module.room.model.response.RoomBackgroundVO;
import com.voice.app.module.room.model.response.RoomCardVO;
import com.voice.app.module.room.model.response.RoomFollowerListVO;
import com.voice.app.module.room.model.response.RoomFollowerVO;
import com.voice.app.module.room.model.response.RoomDetailVO;
import com.voice.app.module.room.model.response.RoomListVO;
import com.voice.app.module.room.model.response.RoomMineVO;
import com.voice.app.module.room.model.response.RoomVO;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.common.api.PageResult;
import com.voice.room.model.RoomBackgroundView;
import com.voice.room.model.RoomFollowerView;
import com.voice.room.model.RoomListQuery;
import com.voice.room.model.RoomView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Core 房间结果转成客户端字段。
 *
 * @author scx
 */
public final class RoomAssembler {
    private RoomAssembler() {
    }

    /** 黑名单只展示目标用户资料和操作人编号。 */
    public static PageResult<RoomBlacklistVO> blacklist(PageResult<RoomBlacklistView> page, Function<RoomBlacklistView, String> url) {
        var items = page.items().stream().map(row -> new RoomBlacklistVO(row.userId(), row.nickname(),
                url.apply(row))).toList();
        return new PageResult<>(items, page.nextCursor());
    }

    /** 创建成功只返回房间号，保留前导零。 */
    public static RoomVO room(RoomView view) {
        return new RoomVO(view.getRoomNo());
    }

    /** 名下没有有效房间时保留建房资格，有房间时复用详情字段和图片地址转换。 */
    public static RoomMineVO mine(boolean canCreate, RoomView room, Function<String, String> publicUrl) {
        return new RoomMineVO(canCreate, room == null ? null : detail(room, publicUrl));
    }

    /** Track 没有跳转目标时整个 data 为空。 */
    public static RoomVO track(String roomNo) {
        return roomNo == null ? null : new RoomVO(roomNo);
    }

    /** 仅映射允许房外查看的基础字段，图片对象键转换为公开地址。 */
    public static RoomDetailVO detail(RoomView view, Function<String, String> publicUrl) {
        // Core 仅给房主填充解散申请状态，后台处理备注不对外展示。
        return new RoomDetailVO(
                view.getRoomNo(),
                view.getOwnerUserId(),
                view.getRoomName(),
                publicUrl.apply(view.getCoverKey()),
                view.getDetailCoverKey(),
                view.getBackgroundKey(),
                view.getAnnouncement(),
                publicUrl.apply(view.getBackgroundKey()),
                view.getIntroduction(),
                view.getCountryCode(),
                view.getAccessType(),
                view.getSeatCount(),
                view.getSeatMode(),
                view.getQueueMode(),
                view.getDissolveReviewStatus() == null ? null : view.getDissolveReviewStatus().name(),
                view.getDissolveExpireTime(),
                view.getCoverReviewStatus() == null ? null : view.getCoverReviewStatus().name());
    }

    /**
     * 列表页。只含未解散的房间。
     *
     * @param page      Core 一页
     * @param publicUrl 对象键转公开地址
     * @return 列表
     */
    public static RoomListVO list(PageResult<RoomView> page, Function<String, String> publicUrl) {
        List<RoomCardVO> items = new ArrayList<>();
        for (RoomView view : page.items()) {
            // 只展示当前查看人可见的头像地址，不向房外返回成员号、会话或存储键。
            List<String> avatars = view.getOnlineAvatarKeys().stream()
                    .map(publicUrl).filter(Objects::nonNull).toList();
            items.add(new RoomCardVO(
                    view.getRoomNo(),
                    view.getRoomName(),
                    publicUrl.apply(view.getCoverKey()),
                    publicUrl.apply(view.getBackgroundKey()),
                    view.getCountryCode(),
                    publicUrl.apply(view.getCountryFlagKey()),
                    view.getAccessType(),
                    view.getOnlineCount(),
                    avatars));
        }
        return new RoomListVO(items, page.nextCursor());
    }

    /**
     * 房间关注人一页。不带回在线和关注关系。
     *
     * @param page      Core 一页
     * @param publicUrl 获取关注人头像地址
     * @return 列表
     */
    public static RoomFollowerListVO followers(PageResult<RoomFollowerView> page, Function<RoomFollowerView, String> publicUrl) {
        List<RoomFollowerVO> items = new ArrayList<>();
        for (RoomFollowerView view : page.items()) {
            // 关注边主键只用来翻页，名单上不暴露。
            items.add(new RoomFollowerVO(
                    view.getUserId(),
                    view.getNickname(),
                    publicUrl.apply(view),
                    view.getFollowedAt()));
        }
        return new RoomFollowerListVO(items, page.nextCursor());
    }

    /**
     * 启用中的背景图。
     *
     * @param rows      图库
     * @param publicUrl 对象键转公开地址
     * @return 客户端列表
     */
    public static List<RoomBackgroundVO> backgrounds(List<RoomBackgroundView> rows, Function<String, String> publicUrl) {
        List<RoomBackgroundVO> items = new ArrayList<>();
        for (RoomBackgroundView row : rows) {
            // 停用已在 Core 滤掉。主键、排序和时间不给选图接口，对象键要留给创建房间。
            items.add(new RoomBackgroundVO(row.getName(), row.getObjectKey(), publicUrl.apply(row.getObjectKey())));
        }
        return items;
    }

    /**
     * 把客户端查询条件转给 Core，保留子类的可选筛选条件和继承的分页参数。
     */
    public static RoomListQuery listQuery(CursorParam query) {
        // 未提供分页对象时使用 Core 默认页大小。
        return query == null ? new RoomListQuery() : query.clone(RoomListQuery.class);
    }
}
