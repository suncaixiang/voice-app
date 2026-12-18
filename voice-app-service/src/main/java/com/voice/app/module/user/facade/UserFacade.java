package com.voice.app.module.user.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.assembler.AuthAssembler;
import com.voice.app.module.auth.model.response.AccountVO;
import com.voice.app.module.user.assembler.OnlineUserAssembler;
import com.voice.app.module.user.assembler.RelationAssembler;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.app.module.user.model.response.OnlineUserListVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountStatus;
import com.voice.user.enums.UserRelationStatus;
import com.voice.user.service.UserRelationService;
import com.voice.user.service.AccountService;
import com.voice.user.service.UserPresenceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 别人主页与全站在线用户。仅展示公开资料，在线状态来自 Redis。
 *
 * @author scx
 */
@Service
public class UserFacade {
    /** 账号。 */
    @Resource
    private AccountService accounts;
    /** 已公开图拼地址。 */
    @Resource
    private MediaStorageService storage;
    /** 是否在线。 */
    @Resource
    private UserPresenceService presence;
    /** 关系和统计。别人主页只给数量，不给红点和上限。 */
    @Resource
    private UserRelationService relations;

    /** 全站名单只绑定当前登录人。没有进房的用户也能查询和被展示。 */
    public OnlineUserListVO online(CursorParam query) {
        // 用户号与账号状态取自同一份登录快照，客户端不能指定查看人或覆盖关注资格。
        var viewer = LoginContext.require();
        var page = presence.onlineUsers(viewer.getUserId(), viewer.getStatus(), query.getCursor(), query.getSize());
        return OnlineUserAssembler.list(page, storage::publicUrl);
    }

    /**
     * 按 8 位用户号取账号。没有或已注销返回 404。头像和背景图用已公开的图。
     *
     * @param userId 8 位用户号
     * @return 客户端看到的账号
     */
    public AccountVO account(String userId) {
        UserAccountDO account = accounts.getByUserId(userId);
        // 没有或已注销都不暴露资料，注销号仍占用户号，不能被打开。
        if (account == null || AccountStatus.CANCELLED.matches(account.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        String viewer = LoginContext.currentUserId();
        int relationStatus = UserRelationStatus.NONE.code();
        // 主页可以不登录。未登录按无关系，不编一个查看人去查。
        if (viewer != null) {
            relationStatus = RelationAssembler.code(relations.relation(viewer, userId));
        }
        // 别人主页用已公开图，不给上限和红点。
        return AuthAssembler.account(account,
                storage.publicUrl(account.getAvatarKey()),
                storage.publicUrl(account.getBackgroundKey()),
                presence.isOnline(account.getUserId()),
                RelationAssembler.statistics(relations.statistics(account.getUserId()), false),
                relationStatus,
                null);
    }
}
