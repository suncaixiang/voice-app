package com.voice.app.module.room.assembler;

import com.voice.app.module.room.model.response.RoomBackgroundVO;
import com.voice.app.module.room.model.response.RoomFollowerListVO;
import com.voice.app.module.room.model.response.RoomListVO;
import com.voice.app.module.room.model.response.RoomVO;
import com.voice.common.api.PageResult;
import com.voice.room.model.RoomBackgroundView;
import com.voice.room.model.RoomFollowerView;
import com.voice.room.model.RoomView;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 核对房间资料、公开封面、在线头像和关注人字段映射。
 *
 * @author scx
 */
class RoomAssemblerTest {
    @Test
    void createKeepsEmptyCoverUrl() {
        RoomView view = view();
        RoomVO vo = RoomAssembler.room(view, key -> key == null ? null : "https://cdn/" + key);
        assertEquals("4829173", vo.roomNo());
        assertEquals("37261948", vo.ownerUserId());
        assertEquals("https://cdn/room-cover/a.jpg", vo.coverUrl());
        assertEquals("https://cdn/admin/b.jpg", vo.backgroundUrl());
        assertEquals(12, vo.seatCount());
        assertEquals("QUEUE", vo.seatMode());
        assertEquals("MANUAL", vo.queueMode());
    }

    /** 封面、背景和国旗都通过已有存储服务生成公开地址，保留房间的国家代码。 */
    @Test
    void listMapsCoverBackgroundAndFlagUrls() {
        var room = view();
        room.setCountryFlagKey("admin/sa.png");
        RoomListVO page = RoomAssembler.list(new PageResult<>(List.of(room), "next"),
                key -> key == null ? null : "https://cdn/" + key);
        assertEquals(1, page.items().size());
        assertEquals("https://cdn/room-cover/a.jpg", page.items().get(0).coverUrl());
        assertEquals("https://cdn/admin/b.jpg", page.items().get(0).backgroundUrl());
        assertEquals("SA", page.items().getFirst().countryCode());
        assertEquals("https://cdn/admin/sa.png", page.items().getFirst().countryFlagUrl());
        assertEquals("next", page.nextCursor());
    }

    /** 卡片在房外只给公开地址，不能因为头像缺失而改变总人数或顺序。 */
    @Test
    void cardsKeepCountsAndOnlyDisplayResolvableAvatars() {
        var busy = view();
        busy.setRoomNo("0123456");
        busy.setOnlineCount(27);
        busy.setOnlineAvatarKeys(List.of("avatar/a.jpg", "missing", "admin/default.png"));
        var empty = view();
        empty.setCoverKey(null);
        // 模拟某张图没有可用公开地址，以及同页另一间空房。
        var result = RoomAssembler.list(new PageResult<>(List.of(busy, empty), null),
                key -> key == null || "missing".equals(key) ? null : "https://cdn/" + key);
        var card = result.items().getFirst();
        assertEquals("0123456", card.roomNo());
        assertEquals("Night Talk", card.roomName());
        assertEquals(27, card.onlineCount());
        assertEquals(List.of("https://cdn/avatar/a.jpg", "https://cdn/admin/default.png"), card.onlineAvatarUrls());
        assertThrows(UnsupportedOperationException.class, () -> card.onlineAvatarUrls().clear());
        assertEquals(0, result.items().getLast().onlineCount());
        assertEquals(List.of(), result.items().getLast().onlineAvatarUrls());
        assertNull(result.items().getLast().coverUrl());
        assertNull(result.items().getLast().countryFlagUrl());
        assertNull(result.nextCursor());
    }

    @Test
    void backgroundsMapImageUrl() {
        RoomBackgroundView row = new RoomBackgroundView();
        row.setName("Night");
        row.setObjectKey("admin/b.jpg");
        List<RoomBackgroundVO> items = RoomAssembler.backgrounds(List.of(row), key -> "https://cdn/" + key);
        assertEquals("Night", items.get(0).name());
        assertEquals("admin/b.jpg", items.get(0).objectKey());
        assertEquals("https://cdn/admin/b.jpg", items.get(0).imageUrl());
    }

    @Test
    void followersMapAvatarUrlAndOmitRelation() {
        RoomFollowerView view = new RoomFollowerView();
        view.setUserId("37261948");
        view.setNickname("Nora");
        view.setAvatarKey("avatar/a.jpg");
        view.setFollowedAt(LocalDateTime.of(2026, 12, 14, 12, 0));
        RoomFollowerListVO page = RoomAssembler.followers(new PageResult<>(List.of(view), "next"),
                key -> key == null ? null : "https://cdn/" + key);
        assertEquals(1, page.items().size());
        assertEquals("37261948", page.items().get(0).userId());
        assertEquals("Nora", page.items().get(0).nickname());
        assertEquals("https://cdn/avatar/a.jpg", page.items().get(0).avatarUrl());
        assertEquals(LocalDateTime.of(2026, 12, 14, 12, 0), page.items().get(0).followedAt());
        assertEquals("next", page.nextCursor());
    }

    @Test
    void emptyBackgroundStaysNull() {
        RoomView view = view();
        view.setCoverKey(null);
        view.setBackgroundKey(null);
        RoomVO vo = RoomAssembler.room(view, key -> key == null ? null : "https://cdn/" + key);
        assertNull(vo.coverUrl());
        assertNull(vo.backgroundUrl());
    }

    private static RoomView view() {
        RoomView view = new RoomView();
        view.setRoomNo("4829173");
        view.setOwnerUserId("37261948");
        view.setRoomName("Night Talk");
        view.setCoverKey("room-cover/a.jpg");
        view.setBackgroundKey("admin/b.jpg");
        view.setIntroduction("late");
        view.setCountryCode("SA");
        view.setAccessType("OPEN");
        view.setSeatCount(12);
        view.setSeatMode("QUEUE");
        view.setQueueMode("MANUAL");
        return view;
    }
}
