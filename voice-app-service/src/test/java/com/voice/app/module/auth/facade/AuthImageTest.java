package com.voice.app.module.auth.facade;

import com.voice.app.context.LoginContext;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.model.UserStatisticsView;
import com.voice.user.service.RedDotService;
import com.voice.user.service.UserPresenceService;
import com.voice.user.service.UserRelationLimitService;
import com.voice.user.service.UserRelationService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 本人资料和公开资料共用账号上的图片键，禁止从待审申请取原图。
 *
 * @author scx
 */
class AuthImageTest {
    /** 当前账号仅展示审核后的公开图，无默认背景时返回空。 */
    @Test
    void usesPublishedImagesForAccountOwner() {
        var facade = new AuthFacade();
        var storage = mock(MediaStorageService.class);
        var relations = mock(UserRelationService.class);
        ReflectionTestUtils.setField(facade, "relations", relations);
        ReflectionTestUtils.setField(facade, "storage", storage);
        ReflectionTestUtils.setField(facade, "relationLimits", mock(UserRelationLimitService.class));
        ReflectionTestUtils.setField(facade, "presence", mock(UserPresenceService.class));
        ReflectionTestUtils.setField(facade, "redDots", mock(RedDotService.class));
        var user = new UserAccountDO();
        user.setUserId("10000001");
        user.setAvatarKey("admin/default.png");
        when(relations.statistics(user.getUserId())).thenReturn(new UserStatisticsView());
        when(storage.publicUrl(user.getAvatarKey())).thenReturn("default-url");
        LoginContext.set(user);
        try {
            var result = facade.account();
            assertEquals("default-url", result.avatarUrl());
            assertNull(result.backgroundUrl());
        } finally {
            // 请求结束必须清理当前账号，防止影响其他用例。
            LoginContext.clear();
        }
    }
}
