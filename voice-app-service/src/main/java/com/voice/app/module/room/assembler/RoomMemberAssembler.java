package com.voice.app.module.room.assembler;

import com.voice.app.module.room.model.response.RoomMemberListVO;
import com.voice.app.module.room.model.response.RoomMemberVO;
import com.voice.app.module.room.model.response.RoomSessionVO;
import com.voice.room.model.RoomMemberPageView;
import com.voice.room.model.RoomMemberView;
import com.voice.room.model.RoomSessionView;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Core 房间成员结果转成客户端字段。
 *
 * @author scx
 */
public final class RoomMemberAssembler {
    private RoomMemberAssembler() {
    }

    /**
     * 没有确认中的在线会话时返回空。
     *
     * @param view Core 结果
     * @return 客户端会话
     */
    public static RoomSessionVO session(RoomSessionView view) {
        // 未确认进房时 current 返回空，不能生成没有会话编号的对象。
        if (view == null) {
            return null;
        }
        return new RoomSessionVO(
                view.roomNo(),
                view.sessionId(),
                view.roomRole().name(),
                view.confirmed(),
                view.onlineCount(),
                view.version(),
                view.rtcUid(),
                view.rtcAppId(),
                view.rtcChannel(),
                view.rtcToken(),
                view.rtcTtl());
    }

    /**
     * 按服务端顺序返回当前查看人可见的头像地址，进房时间换成 UTC+3。
     *
     * @param page      Core 一页
     * @param publicUrl 当前查看人可见的成员头像
     * @return 列表
     */
    public static RoomMemberListVO list(RoomMemberPageView page, Function<RoomMemberView, String> publicUrl) {
        List<RoomMemberVO> items = new ArrayList<>();
        // 沿用 Redis 排序，避免客户端翻页时角色或进房顺序错位。
        for (RoomMemberView row : page.items()) {
            items.add(new RoomMemberVO(
                    row.userId(),
                    row.nickname(),
                    publicUrl.apply(row),
                    row.roomRole().name(),
                    row.online(),
                    joinedAt(row.joinTime())));
        }
        return new RoomMemberListVO(items, page.nextCursor(), page.version());
    }

    /**
     * Redis 记的是纪元毫秒，客户端展示用业务时区。
     */
    private static LocalDateTime joinedAt(Long joinTime) {
        if (joinTime == null) {
            return null;
        }
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(joinTime), ZoneOffset.ofHours(3));
    }
}
