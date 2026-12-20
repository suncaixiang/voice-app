package com.voice.app.module.room.controller;

import com.voice.room.model.view.RoomBlacklistView;
import com.voice.room.service.RoomBlacklistService;
import com.voice.app.module.room.facade.RoomBlacklistFacade;
import com.voice.room.service.RoomSeatSettingService;
import com.voice.app.module.room.facade.RoomSeatSettingFacade;
import com.voice.room.model.command.RoomInfoCommand;
import com.voice.room.service.RoomInfoService;
import com.voice.room.enums.RoomRole;
import com.voice.room.model.command.RoomSessionCommand;
import com.voice.app.context.RoomContext;
import com.voice.app.module.room.facade.RoomSessionFacade;
import com.voice.app.module.room.facade.RoomInfoFacade;
import com.voice.app.context.LoginContext;
import com.voice.app.module.room.RoomSessionInterceptor;
import com.voice.app.module.room.facade.RoomBackgroundFacade;
import com.voice.app.module.room.facade.RoomFacade;
import com.voice.app.module.room.facade.RoomFollowFacade;
import com.voice.room.service.RoomFollowService;
import com.voice.common.api.PageResult;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.model.RoomListQuery;
import com.voice.room.model.RoomView;
import com.voice.room.service.RoomService;
import com.voice.user.dataobject.UserAccountDO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 核对首页、发现页和在线房间在进房前读取的卡片字段与分页契约。
 *
 * @author scx
 */
class RoomCardControllerTest {
    /** 两个房外列表均经过实际的房间会话拦截器和图片转换。 */
    private static MockMvc mvc(RoomService service) {
        var storage = mock(MediaStorageService.class);
        when(storage.publicUrl(anyString())).thenAnswer(call -> "https://cdn.example/" + call.getArgument(0));
        var facade = new RoomFacade();
        ReflectionTestUtils.setField(facade, "rooms", service);
        ReflectionTestUtils.setField(facade, "storage", storage);
        var controller = new RoomController();
        ReflectionTestUtils.setField(controller, "rooms", facade);
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new com.voice.infrastructure.web.GlobalExceptionHandler())
                .addInterceptors(new RoomSessionInterceptor()).build();
    }

    /** 测试之间清理请求用户。 */
    @org.junit.jupiter.api.AfterEach
    void clearViewer() {
        LoginContext.clear();
    }

    /** 管理员可以整表提交资料，普通成员和缺少封面的请求不能写入。 */
    @Test
    void updateRequiresManagerAndCover() throws Exception {
        var service = mock(RoomInfoService.class);
        var sessions = mock(RoomSessionFacade.class);
        var interceptor = new RoomSessionInterceptor();
        ReflectionTestUtils.setField(interceptor, "sessions", sessions);
        var facade = new RoomInfoFacade();
        ReflectionTestUtils.setField(facade, "service", service);
        var controller = new RoomInfoController();
        ReflectionTestUtils.setField(controller, "facade", facade);
        var client = MockMvcBuilders.standaloneSetup(controller).addInterceptors(interceptor)
                .setControllerAdvice(new com.voice.infrastructure.web.GlobalExceptionHandler()).build();
        var actor = new RoomSessionCommand("0123456", "12345678", "login", "sid", "REGULAR", "NORMAL");
        when(sessions.requireSession("sid")).thenReturn(new RoomContext(actor, RoomRole.ADMIN),
                new RoomContext(actor, RoomRole.ADMIN), new RoomContext(actor, RoomRole.MEMBER));
        String url = "/room/info/update";
        String body = """
                {"roomNo":"0123456","roomName":"Room","coverKey":"cover","announcement":"hello"}
                """;
        client.perform(post(url).header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.data").doesNotExist());
        client.perform(post(url).header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                .content(body.replace("coverKey", "other"))).andExpect(status().isBadRequest());
        client.perform(post(url).header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isForbidden());
        var input = ArgumentCaptor.forClass(RoomInfoCommand.class);
        verify(service).update(org.mockito.ArgumentMatchers.eq(actor), input.capture());
        assertEquals("hello", input.getValue().getAnnouncement());
        assertEquals("cover", input.getValue().getCoverKey());
        assertNull(input.getValue().getIntroduction());
    }

    /** 数字校验发生在转换阶段，整数枚举以外的值由 Core 校验。 */
    @Test
    void rejectsFractionalSeatCountBeforeDispatch() throws Exception {
        var service = mock(RoomSeatSettingService.class);
        var facade = new RoomSeatSettingFacade();
        ReflectionTestUtils.setField(facade, "service", service);
        var controller = new RoomSeatSettingController();
        ReflectionTestUtils.setField(controller, "facade", facade);
        var actor = new RoomSessionCommand("0123456", "12345678", "login", "sid", "REGULAR", "NORMAL");
        var client = managed(controller, actor);
        String path = "/room/seat/count/update";
        for (String number : List.of("6.9", "12.01", "24.01", "2.99", "null", "\"6\"")) {
            client.perform(post(path).header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"roomNo\":\"0123456\",\"seatCount\":" + number + "}"))
                    .andExpect(status().isBadRequest());
        }
        org.mockito.Mockito.verifyNoInteractions(service);
        client.perform(post(path).header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomNo\":\"0123456\",\"seatCount\":6}")).andExpect(status().isOk());
        verify(service).updateSeatCount(actor, 6);
    }

    /** 黑名单只返回目标资料与操作人编号，客户端指定的其他房间不能用于查询。 */
    @Test
    void blacklistUsesConfirmedRoomAndPublicProfile() throws Exception {
        var service = mock(RoomBlacklistService.class);
        var facade = new RoomBlacklistFacade();
        var storage = mock(MediaStorageService.class);
        when(storage.publicUrl("avatar")).thenReturn("https://cdn.example/avatar");
        ReflectionTestUtils.setField(facade, "service", service);
        ReflectionTestUtils.setField(facade, "storage", storage);
        var controller = new RoomBlacklistController();
        ReflectionTestUtils.setField(controller, "facade", facade);
        var actor = new RoomSessionCommand("0123456", "12345678", "login", "sid", "REGULAR", "NORMAL");
        var client = managed(controller, actor);
        var user = new RoomBlacklistView("87654321", "Luna", "avatar", actor.userId(), null);
        when(service.list(actor, null, null)).thenReturn(new PageResult<>(List.of(user), "next"));
        String path = "/room/blacklist/list";
        client.perform(post(path).header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomNo\":\"0123456\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].operatorUserId").value(actor.userId()))
                .andExpect(jsonPath("$.data.items[0].avatarUrl").value("https://cdn.example/avatar"))
                .andExpect(jsonPath("$.data.items[0].operatorName").doesNotExist())
                .andExpect(jsonPath("$.data.nextCursor").value("next"));
        client.perform(post(path).header("X-Room-Session-Id", "sid").contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomNo\":\"1123456\"}")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40313));
        verify(service).list(actor, null, null);
    }

    /** 通过真实拦截器绑定已确认在房的管理会话。 */
    private static MockMvc managed(Object controller, RoomSessionCommand actor) {
        var sessions = mock(RoomSessionFacade.class);
        var interceptor = new RoomSessionInterceptor();
        ReflectionTestUtils.setField(interceptor, "sessions", sessions);
        when(sessions.requireSession("sid")).thenReturn(new RoomContext(actor, RoomRole.ADMIN));
        return MockMvcBuilders.standaloneSetup(controller).addInterceptors(interceptor)
                .setControllerAdvice(new com.voice.infrastructure.web.GlobalExceptionHandler()).build();
    }

    /** 房外可按字符串房间号查询详情，密码房不返回任何密码字段。 */
    @Test
    void detailReturnsPublicInformation() throws Exception {
        var service = mock(RoomService.class);
        var room = new RoomView();
        room.setRoomNo("0123456");
        room.setOwnerUserId("37261948");
        room.setAccessType("PASSWORD");
        room.setSeatCount(12);
        room.setSeatMode("QUEUE");
        room.setQueueMode("AUTO");
        room.setCoverKey("admin/default.png");
        room.setBackgroundKey("admin/night.png");
        room.setAnnouncement("公告");
        room.setModified(java.time.LocalDateTime.of(2026, 12, 18, 9, 30));
        room.setDetailCoverKey("room/original.png");
        var viewer = new UserAccountDO();
        viewer.setUserId("12345678");
        LoginContext.set(viewer);
        when(service.detail("0123456", "12345678")).thenReturn(room);
        var client = mvc(service);
        client.perform(post("/room/detail/0123456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roomNo").value("0123456"))
                .andExpect(jsonPath("$.data.ownerUserId").value("37261948"))
                .andExpect(jsonPath("$.data.accessType").value("PASSWORD"))
                .andExpect(jsonPath("$.data.seatCount").value(12))
                .andExpect(jsonPath("$.data.seatMode").value("QUEUE"))
                .andExpect(jsonPath("$.data.queueMode").value("AUTO"))
                .andExpect(jsonPath("$.data.coverUrl").value("https://cdn.example/admin/default.png"))
                .andExpect(jsonPath("$.data.coverKey").value("room/original.png"))
                .andExpect(jsonPath("$.data.modified").doesNotExist())
                .andExpect(jsonPath("$.data.announcement").value("公告"))
                .andExpect(jsonPath("$.data.backgroundKey").value("admin/night.png"))
                .andExpect(jsonPath("$.data.backgroundUrl").value("https://cdn.example/admin/night.png"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
        client.perform(post("/room/detail/123456"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000));
        client.perform(post("/room/detail/123456x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000));
        verify(service).detail("0123456", "12345678");
        org.mockito.Mockito.verifyNoMoreInteractions(service);
    }

    /** 拆分后图库和关注仍允许房外访问，关注身份取自登录上下文。 */
    @Test
    void backgroundsAndFollowsUseSeparateFacades() throws Exception {
        var rooms = mock(com.voice.room.service.RoomBackgroundService.class);
        var storage = mock(MediaStorageService.class);
        var follows = mock(RoomFollowService.class);
        var gallery = new RoomBackgroundFacade();
        ReflectionTestUtils.setField(gallery, "backgroundService", rooms);
        ReflectionTestUtils.setField(gallery, "storage", storage);
        var backgrounds = new RoomBackgroundController();
        ReflectionTestUtils.setField(backgrounds, "backgroundFacade", gallery);
        var followFacade = new RoomFollowFacade();
        ReflectionTestUtils.setField(followFacade, "follows", follows);
        ReflectionTestUtils.setField(followFacade, "storage", storage);
        var controller = new RoomFollowController();
        ReflectionTestUtils.setField(controller, "follows", followFacade);
        var mvc = MockMvcBuilders.standaloneSetup(backgrounds, controller)
                .addInterceptors(new RoomSessionInterceptor()).build();
        var viewer = new UserAccountDO();
        viewer.setUserId("12345678");
        LoginContext.set(viewer);
        try {
            mvc.perform(post("/room/backgrounds")).andExpect(status().isOk());
            for (String path : List.of("/room/follow", "/room/unfollow")) {
                mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNo\":\"0123456\"}")).andExpect(status().isOk());
            }
            verify(rooms).listEnabledBackgrounds();
            verify(follows).follow("12345678", "0123456");
            verify(follows).unfollow("12345678", "0123456");
        } finally {
            LoginContext.clear();
        }
    }

    /** 只复制用户主动选择的国家，保留继承的分页字段。未选择或清空国家时不填默认值。 */
    @Test
    void listForwardsOnlyExplicitCountryAndInheritedCursor() throws Exception {
        var service = mock(RoomService.class);
        when(service.list(any())).thenReturn(new PageResult<>(List.of(), null));
        var mvc = mvc(service);
        // 登录资料已配置国家，也只能按本次请求明确选择的国家查询。
        var viewer = new UserAccountDO();
        viewer.setUserId("12345678");
        viewer.setCountryCode("SA");
        LoginContext.set(viewer);
        try {
            mvc.perform(post("/room/list").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"countryCode":"AE","cursor":"previous","size":7}
                                    """))
                    .andExpect(status().isOk());
            mvc.perform(post("/room/list").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isOk());
            mvc.perform(post("/room/list").contentType(MediaType.APPLICATION_JSON).content("{\"countryCode\":null}"))
                    .andExpect(status().isOk());
        } finally {
            LoginContext.clear();
        }

        var query = ArgumentCaptor.forClass(RoomListQuery.class);
        verify(service, times(3)).list(query.capture());
        var calls = query.getAllValues();
        assertEquals("AE", calls.getFirst().getCountryCode());
        assertEquals("previous", calls.getFirst().getCursor());
        assertEquals(7, calls.getFirst().getSize());
        assertNull(calls.get(1).getCountryCode());
        assertNull(calls.getLast().getCountryCode());
        verify(service, never()).online(any());
    }

    /** 在线入口沿用卡片结构，只调用在线房间查询，并透传客户端的翻页位置。 */
    @Test
    void onlineUsesItsOwnCursorWithoutRoomSession() throws Exception {
        var service = mock(RoomService.class);
        var room = new RoomView();
        room.setRoomNo("0123456");
        room.setOwnerUserId("11223344");
        room.setCoverKey("cover.jpg");
        room.setCountryFlagKey("admin/sa.png");
        room.setOnlineCount(1);
        room.setOnlineAvatarKeys(List.of("avatar.jpg"));
        when(service.online(any())).thenReturn(new PageResult<>(List.of(room), "next"));

        mvc(service).perform(post("/room/online").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursor\":\"previous\",\"size\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nextCursor").value("next"))
                .andExpect(jsonPath("$.data.items[0].roomNo").value("0123456"))
                .andExpect(jsonPath("$.data.items[0].coverUrl").value("https://cdn.example/cover.jpg"))
                .andExpect(jsonPath("$.data.items[0].countryFlagUrl").value("https://cdn.example/admin/sa.png"))
                .andExpect(jsonPath("$.data.items[0].onlineCount").value(1))
                .andExpect(jsonPath("$.data.items[0].onlineAvatarUrls[0]").value("https://cdn.example/avatar.jpg"))
                .andExpect(jsonPath("$.data.items[0].ownerUserId").doesNotExist());
        var query = ArgumentCaptor.forClass(RoomListQuery.class);
        verify(service).online(query.capture());
        assertEquals("previous", query.getValue().getCursor());
        assertEquals(2, query.getValue().getSize());
        verify(service, never()).list(any());
    }

    /** 卡片仅返回展示所需的地址和人数，空房也必须有明确的零和空数组。 */
    @Test
    void listExposesOnlyPublicImagesWithoutRoomSession() throws Exception {
        var service = mock(RoomService.class);
        var room = new RoomView();
        room.setRoomNo("0123456");
        room.setRoomName("Night Talk");
        room.setOwnerUserId("11223344");
        room.setCoverKey("cover.jpg");
        room.setCountryCode("SA");
        room.setCountryFlagKey("admin/sa.png");
        room.setOnlineCount(12);
        // 接口一次给全九张轮播头像，三个可见位置由客户端控制。
        room.setOnlineAvatarKeys(IntStream.rangeClosed(1, 9).mapToObj(i -> "avatar/" + i + ".jpg").toList());
        var empty = new RoomView();
        empty.setRoomNo("0123457");
        empty.setCountryCode("AE");
        when(service.list(any())).thenReturn(new PageResult<>(List.of(room, empty), "next"));
        // 列表请求不传房间号或房间会话，仍使用原有的游标请求体。
        mvc(service).perform(post("/room/list").contentType(MediaType.APPLICATION_JSON).content("{\"size\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nextCursor").value("next"))
                .andExpect(jsonPath("$.data.items[0].roomNo").value("0123456"))
                .andExpect(jsonPath("$.data.items[0].roomName").value("Night Talk"))
                .andExpect(jsonPath("$.data.items[0].coverUrl").value("https://cdn.example/cover.jpg"))
                .andExpect(jsonPath("$.data.items[0].countryCode").value("SA"))
                .andExpect(jsonPath("$.data.items[0].countryFlagUrl").value("https://cdn.example/admin/sa.png"))
                .andExpect(jsonPath("$.data.items[0].countryFlagKey").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].onlineCount").value(12))
                .andExpect(jsonPath("$.data.items[0].onlineAvatarUrls.length()").value(9))
                .andExpect(jsonPath("$.data.items[0].onlineAvatarUrls[0]").value("https://cdn.example/avatar/1.jpg"))
                .andExpect(jsonPath("$.data.items[0].onlineAvatarUrls[8]").value("https://cdn.example/avatar/9.jpg"))
                .andExpect(jsonPath("$.data.items[0].ownerUserId").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].onlineAvatarKeys").doesNotExist())
                .andExpect(jsonPath("$.data.items[1].countryCode").value("AE"))
                .andExpect(jsonPath("$.data.items[1].countryFlagUrl").isEmpty())
                .andExpect(jsonPath("$.data.items[1].onlineCount").value(0))
                .andExpect(jsonPath("$.data.items[1].onlineAvatarUrls").isArray())
                .andExpect(jsonPath("$.data.items[1].onlineAvatarUrls").isEmpty());
    }
}
