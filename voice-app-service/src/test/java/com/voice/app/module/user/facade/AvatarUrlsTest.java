package com.voice.app.module.user.facade;

import com.voice.app.context.LoginContext;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.service.ProfileImageDisplayService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 验证同页头像只补查本人和缺图用户，切换查看人不能沿用原图预览。
 *
 * @author scx
 */
class AvatarUrlsTest {
    /** 同一个用户重复出现只查一次，退出登录后复用原始资料仍然只看到公开图。 */
    @Test
    void scopesPreviewToThisViewerAndPage() {
        var images = mock(ProfileImageDisplayService.class);
        var storage = mock(MediaStorageService.class);
        var urls = new AvatarUrls(images, storage);
        var self = new UserAccountDO();
        self.setUserId("10000001");
        self.setAvatarKey("avatar/old");
        var other = new UserAccountDO();
        other.setUserId("10000002");
        other.setAvatarKey("avatar/public");
        var missing = new UserAccountDO();
        missing.setUserId("10000003");
        missing.setAvatarKey("admin/legacy");
        var ids = List.of(self.getUserId(), missing.getUserId());
        when(images.avatars(self.getUserId(), ids)).thenReturn(Map.of(self.getUserId(), "new", missing.getUserId(), "default"));
        when(storage.publicUrl("new")).thenReturn("preview-url");
        when(storage.publicUrl("default")).thenReturn("default-url");
        when(storage.publicUrl("avatar/public")).thenReturn("public-url");
        when(storage.publicUrl("avatar/old")).thenReturn("old-url");
        LoginContext.set(self);
        try {
            var page = urls.forPage(List.of(self, other, missing, self), UserAccountDO::getUserId, UserAccountDO::getAvatarKey);
            assertEquals("preview-url", page.apply(self));
            assertEquals("public-url", page.apply(other));
            assertEquals("default-url", page.apply(missing));
        } finally {
            LoginContext.clear();
        }
        var anonymous = urls.forPage(List.of(self), UserAccountDO::getUserId, UserAccountDO::getAvatarKey);
        assertEquals("old-url", anonymous.apply(self));
        verify(images).avatars(self.getUserId(), ids);
        verifyNoMoreInteractions(images);
    }
}
