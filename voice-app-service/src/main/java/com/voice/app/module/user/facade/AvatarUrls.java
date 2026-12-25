package com.voice.app.module.user.facade;

import com.voice.app.context.LoginContext;
import com.voice.user.util.ProfileImages;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.service.ProfileImageDisplayService;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 一页用户的头像地址。复用已有公开键，仅批量补齐缺图和当前登录人的预览。
 *
 * @author scx
 */
@Component
public class AvatarUrls {
    /** 选择可见的对象键。 */
    private final ProfileImageDisplayService images;
    /** 把已选择的键转为客户端地址。 */
    private final MediaStorageService storage;

    /** 用户列表、动态、聊天和房间共用同一套展示规则。 */
    public AvatarUrls(ProfileImageDisplayService images, MediaStorageService storage) {
        this.images = images;
        this.storage = storage;
    }

    /** 预览只保留在当前请求的转换函数中，禁止回写到共享资料或成员快照。 */
    public <T> Function<T, String> forPage(List<T> rows, Function<T, String> id, Function<T, String> key) {
        String viewer = LoginContext.currentUserId();
        var selected = new LinkedHashSet<String>();
        for (T row : rows) {
            String userId = id.apply(row);
            String published = key.apply(row);
            if (userId != null && (userId.equals(viewer) || ProfileImages.publicKey(published) == null)) {
                selected.add(userId);
            }
        }
        Map<String, String> overrides = selected.isEmpty() ? Map.of() : images.avatars(viewer, List.copyOf(selected));
        return row -> {
            String userId = id.apply(row);
            String visible = selected.contains(userId) ? overrides.get(userId) : key.apply(row);
            return storage.publicUrl(visible);
        };
    }
}
