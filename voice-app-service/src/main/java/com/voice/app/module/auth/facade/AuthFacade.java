package com.voice.app.module.auth.facade;

import com.voice.app.context.ClientContext;
import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.assembler.AuthAssembler;
import com.voice.app.module.auth.model.request.LoginDTO;
import com.voice.app.module.auth.model.response.AccountVO;
import com.voice.app.module.auth.model.response.LoginVO;
import com.voice.app.module.auth.model.response.RefreshVO;
import com.voice.app.module.user.assembler.RelationAssembler;
import com.voice.app.module.user.model.request.CompleteProfileDTO;
import com.voice.app.module.user.model.response.UserStatisticsVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.room.service.RoomService;
import com.voice.user.bo.LoginResultBO;
import com.voice.user.bo.ProfileResultBO;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.dto.ClientStamp;
import com.voice.user.enums.ProfileOutcome;
import com.voice.user.model.command.CompleteProfileCommand;
import com.voice.user.model.command.LoginCommand;
import com.voice.user.service.RedDotService;
import com.voice.user.model.UserStatisticsView;
import com.voice.user.service.UserRelationLimitService;
import com.voice.user.service.UserRelationService;
import com.voice.user.service.AccountService;
import com.voice.user.service.LoginService;
import com.voice.user.service.UserPresenceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 客户端登录场景的编排。业务规则仍在 Core。
 *
 * @author scx
 */
@Service
public class AuthFacade {
    @Resource
    private LoginService logins;
    @Resource
    private AccountService accounts;
    @Resource
    private MediaStorageService storage;
    /** 当前账号是否在线。 */
    @Resource
    private UserPresenceService presence;
    /** 关注统计。 */
    @Resource
    private UserRelationService relations;
    /** 关注和好友上限。 */
    @Resource
    private UserRelationLimitService relationLimits;
    /** 三类红点。 */
    @Resource
    private RedDotService redDots;
    /** 资料更新和房间国家同步共用一个写事务。 */
    @Resource
    private TransactionTemplate transactions;
    /** 房主改国家时同步房间。 */
    @Resource
    private RoomService rooms;

    /**
     * 登录或注册，并组装客户端看到的凭证和账号。
     */
    public LoginVO login(LoginDTO request, String ip) {
        // 登录凭证只传给登录命令，设备信息以请求头解析结果为准。
        LoginResultBO issued = logins.login(
                new LoginCommand(request.method(), request.identityToken()),
                new ClientStamp(ClientContext.deviceId(), ClientContext.appVersion(), ClientContext.platform(), ClientContext.language()),
                ip);
        return AuthAssembler.login(issued, view(issued.account()));
    }

    /**
     * 轮换凭证。Bearer 由接口层补上。
     */
    public RefreshVO refresh(String refreshToken) {
        return AuthAssembler.refresh(logins.refresh(refreshToken));
    }

    /**
     * 当前登录账号。
     */
    public AccountVO account() {
        return view(LoginContext.require());
    }

    /**
     * 保存资料后，按结果返回账号或原来的业务错误。
     */
    public AccountVO complete(CompleteProfileDTO request) {
        ProfileResultBO result = accounts.complete(LoginContext.require(), profile(request));
        // Core 用结果码表示拒绝。这里改成对应业务错误，避免客户端把账号当成已完善。
        if (result.outcome() == ProfileOutcome.UNDERAGE) {
            throw new BizException(ErrorCode.UNDERAGE);
        }
        if (result.outcome() == ProfileOutcome.DEVICE_LIMIT) {
            throw new BizException(ErrorCode.DEVICE_LIMIT);
        }
        if (result.outcome() == ProfileOutcome.IP_LIMIT) {
            throw new BizException(ErrorCode.IP_LIMIT);
        }
        return view(result.account());
    }

    /** 修改资料并同步房间国家，写事务提交后直接返回。 */
    public void update(CompleteProfileDTO request) {
        UserAccountDO account = LoginContext.require();
        CompleteProfileCommand changes = profile(request);
        transactions.executeWithoutResult(tx -> {
            // 更新会修改当前账号对象，必须先保留原国家，才能判断是否需要同步。
            String previous = account.getCountryCode();
            UserAccountDO saved = accounts.updateProfile(account, changes);
            String next = saved.getCountryCode();
            // 国家同步失败时一并回滚资料，空国家不覆盖已有房间。
            if (next != null && !next.isBlank() && !next.equals(previous)) {
                rooms.syncOwnerCountry(saved.getUserId(), next);
            }
        });
    }

    /**
     * 退出当前登录。账号保留，当前凭证立即失效。
     */
    public void logout() {
        // 退出仅撤销当前请求认证过的登录。
        LoginContext login = LoginContext.requireSession();
        logins.logout(login.getAccount(), login.getSessionId());
    }

    /**
     * 注销当前账号，并让登录会话立即失效。
     */
    public void cancel() {
        logins.cancel(LoginContext.require());
    }

    /** 资料请求和命令均为不可变记录，显式保留未传与清空的区别。 */
    private static CompleteProfileCommand profile(CompleteProfileDTO request) {
        return new CompleteProfileCommand(
                request.nickname(), request.introduction(), request.avatarKey(), request.backgroundKey(),
                request.gender(), request.birthDate(), request.countryCode());
    }

    /**
     * 本人和其他用户读取同一份审核后的公开图，保留个人统计、上限和红点。
     */
    private AccountVO view(UserAccountDO account) {
        UserStatisticsView counts = relations.statistics(account.getUserId());
        var limits = relationLimits.current();
        counts.setFollowingLimit(limits.followingLimit());
        counts.setFriendLimit(limits.friendLimit());
        // 本人中心带上限。关系只在看别人时有意义，自己看自己留空，避免被当成已关注。
        UserStatisticsVO statistics = RelationAssembler.statistics(counts, true);
        return AuthAssembler.account(account,
                storage.publicUrl(account.getAvatarKey()),
                storage.publicUrl(account.getBackgroundKey()),
                presence.isOnline(account.getUserId()),
                statistics,
                null,
                RelationAssembler.redDots(redDots.list(account.getUserId())));
    }
}
