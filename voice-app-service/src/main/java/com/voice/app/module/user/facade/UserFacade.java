package com.voice.app.module.user.facade;

import com.voice.user.service.UserBlacklistService;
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
import com.voice.user.service.UserRelationService;
import com.voice.user.service.AccountService;
import com.voice.user.service.ProfileImageDisplayService;
import com.voice.user.service.UserPresenceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 个人主页与全站在线用户。按查看人选择图片，在线状态来自 Redis。
 *
 * @author scx
 */
@Service
public class UserFacade {
    /** 个人拉黑与双向互动权限。 */
    @jakarta.annotation.Resource
    private UserBlacklistService blacklist;

    /** 账号。 */
    @Resource
    private AccountService accounts;
    /** 将查看人可见的对象键转为地址。 */
    @Resource
    private MediaStorageService storage;
    /** 按当前查看人批量选择头像地址。 */
    @Resource
    private AvatarUrls avatars;
    /** 按当前查看人选择头像、背景与审核信息。 */
    @Resource
    private ProfileImageDisplayService images;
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
        return OnlineUserAssembler.list(page, storage::publicUrl,
                avatars.forPage(page.items(), row -> row.userId(), row -> row.avatarKey()));
    }

    /**
     * 按 8 位用户号取账号。没有或已注销返回 404。仅查看自己时返回待审图片。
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
        String viewer = LoginContext.requireUserId();
        // 与资料卡共用同一快照，受限时不加载图片、在线状态和统计。
        var state = blacklist.state(viewer, account.getUserId());
        if (state.restricted()) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        int relationStatus = state.relation().code();
        // 查看自己的主页可以预览待审图片，其他人只能看到公开图。
        var profileImages = images.profile(viewer, account.getUserId(), account.getGender(),
                account.getAvatarKey(), account.getBackgroundKey());
        return AuthAssembler.account(account, profileImages, storage::publicUrl,
                presence.isOnline(account.getUserId()),
                RelationAssembler.statistics(relations.statistics(account.getUserId()), false),
                relationStatus,
                null);
    }
}
