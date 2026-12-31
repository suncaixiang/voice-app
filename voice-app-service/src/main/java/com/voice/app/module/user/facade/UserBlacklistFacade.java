package com.voice.app.module.user.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.app.module.user.model.request.UserBlacklistDTO;
import com.voice.app.module.user.model.response.UserBlacklistVO;
import com.voice.common.api.PageResult;
import com.voice.user.model.BlacklistMember;
import com.voice.user.service.UserBlacklistService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 绑定登录身份，组装个人黑名单可见资料。
 *
 * @author scx
 */
@Service
public class UserBlacklistFacade {
    /** 拉黑和解除。 */
    @Resource
    private UserBlacklistService service;
    /** 公开头像。 */
    @Resource
    private AvatarUrls avatars;

    /** 以当前账号发起。 */
    public void add(UserBlacklistDTO request) {
        service.add(LoginContext.requireUserId(), request.userId());
    }

    /** 解除当前账号设置的拉黑。 */
    public void remove(UserBlacklistDTO request) {
        service.remove(LoginContext.requireUserId(), request.userId());
    }

    /** 名单不包含在线状态和反向拉黑信息。 */
    public PageResult<UserBlacklistVO> list(CursorParam request) {
        var page = service.list(LoginContext.requireUserId(), request.getCursor(), request.getSize());
        var urls = avatars.forPage(page.items(), BlacklistMember::userId, BlacklistMember::avatarKey);
        var items = page.items().stream()
                .map(row -> new UserBlacklistVO(row.userId(), row.nickname(), urls.apply(row))).toList();
        return new PageResult<>(items, page.nextCursor());
    }
}
