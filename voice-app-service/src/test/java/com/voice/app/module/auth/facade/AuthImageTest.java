package com.voice.app.module.auth.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.user.model.request.CompleteProfileDTO;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.service.RoomService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.model.RelationLimits;
import com.voice.user.model.UserStatisticsView;
import com.voice.user.service.AccountService;
import com.voice.user.service.RedDotService;
import com.voice.user.service.UserPresenceService;
import com.voice.user.service.UserRelationLimitService;
import com.voice.user.service.UserRelationService;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 本人资料使用按查看人选出的图片和审核状态。
 *
 * @author scx
 */
class AuthImageTest {
    /** 本人可预览新背景，拒绝的头像只返回默认图地址。 */
    @Test
    void usesSubmittedImagesForAccountOwner() {
        var facade = new AuthFacade();
        var storage = mock(MediaStorageService.class);
        var relations = mock(UserRelationService.class);
        ReflectionTestUtils.setField(facade, "relations", relations);
        ReflectionTestUtils.setField(facade, "storage", storage);
        var limits = mock(UserRelationLimitService.class);
        org.mockito.Mockito.when(limits.current()).thenReturn(new RelationLimits(1000, 500));
        ReflectionTestUtils.setField(facade, "relationLimits", limits);
        ReflectionTestUtils.setField(facade, "presence", mock(UserPresenceService.class));
        ReflectionTestUtils.setField(facade, "redDots", mock(RedDotService.class));
        var user = new UserAccountDO();
        user.setUserId("10000001");
        user.setAvatarKey("admin/default.png");
        when(relations.statistics(user.getUserId())).thenReturn(new UserStatisticsView());
        when(storage.publicUrl(user.getAvatarKey())).thenReturn("default-url");
        var images = mock(com.voice.user.service.ProfileImageDisplayService.class);
        ReflectionTestUtils.setField(facade, "images", images);
        when(images.profile(user.getUserId(), user.getUserId(), null, user.getAvatarKey(), null))
                .thenReturn(new com.voice.user.model.ProfileImagePair(
                        new com.voice.user.model.ProfileImageView(user.getAvatarKey(), null, com.voice.user.enums.ImageReviewStatus.REJECTED),
                        new com.voice.user.model.ProfileImageView("new", "new", com.voice.user.enums.ImageReviewStatus.PENDING)));
        when(storage.publicUrl("new")).thenReturn("new-url");
        LoginContext.set(user);
        try {
            var result = facade.account();
            assertEquals("default-url", result.avatarUrl());
            assertNull(result.avatarKey());
            assertEquals("REJECTED", result.avatarReviewStatus());
            assertEquals("new-url", result.backgroundUrl());
            assertEquals("new", result.backgroundKey());
            assertEquals("PENDING", result.backgroundReviewStatus());
        } finally {
            // 请求结束必须清理当前账号，防止影响其他用例。
            LoginContext.clear();
        }
    }

    /** 资料与房间国家一起提交或回滚，不触发展示查询。 */
    @Test
    void updatesCountryWithoutLoadingStatistics() {
        var facade = new AuthFacade();
        var manager = mock(PlatformTransactionManager.class);
        var status = mock(TransactionStatus.class);
        when(manager.getTransaction(any())).thenReturn(status);
        var accounts = mock(AccountService.class);
        var rooms = mock(RoomService.class);
        var relations = mock(UserRelationService.class);
        ReflectionTestUtils.setField(facade, "transactions", new TransactionTemplate(manager));
        ReflectionTestUtils.setField(facade, "accounts", accounts);
        ReflectionTestUtils.setField(facade, "rooms", rooms);
        ReflectionTestUtils.setField(facade, "relations", relations);
        var user = new UserAccountDO();
        user.setUserId("10000001");
        user.setCountryCode("AE");
        // 国家变化由 Core 在锁内判定，Facade 只负责同步。
        when(accounts.updateProfile(org.mockito.ArgumentMatchers.eq(user.getUserId()), any())).thenReturn("SA");
        LoginContext.set(user);
        try {
            var dto = new CompleteProfileDTO("Nora", null, null, null, "FEMALE", "2000-01-15", "SA");
            facade.update(dto);
            var order = inOrder(accounts, rooms, manager);
            order.verify(accounts).updateProfile(any(), any());
            order.verify(rooms).syncOwnerCountry(user.getUserId(), "SA");
            order.verify(manager).commit(status);
            org.mockito.Mockito.verifyNoInteractions(relations);

            // 国家同步失败则写事务回滚。
            user.setCountryCode("AE");
            org.mockito.Mockito.doThrow(new IllegalStateException("sync")).when(rooms)
                    .syncOwnerCountry(user.getUserId(), "SA");
            assertThrows(IllegalStateException.class, () -> facade.update(dto));
            order.verify(rooms).syncOwnerCountry(user.getUserId(), "SA");
            order.verify(manager).rollback(status);
            org.mockito.Mockito.verifyNoInteractions(relations);
        } finally {
            LoginContext.clear();
        }
    }
}
