package com.voice.app.context;

import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.enums.AccountType;

/**
 * 当前请求已登录的账号。由登录过滤器写入，请求结束时清掉。
 *
 * @author scx
 */
public final class LoginContext {
    /** 账号和登录会话由同一次认证产生，在线程上一起绑定和清除。 */
    private static final ThreadLocal<LoginContext> BOUND_LOGIN = new ThreadLocal<>();
    /** 过滤器从业务库核验过的账号。 */
    private final UserAccountDO account;
    /** 登录设备凭证对应的会话编号，不用于房间身份判断。 */
    private final String sessionId;

    private LoginContext(UserAccountDO account, String sessionId) {
        this.account = account;
        this.sessionId = sessionId;
    }

    /**
     * 登录过滤器写入当前账号。
     */
    public static void set(UserAccountDO account) {
        set(account, null);
    }

    /** 绑定同一次令牌校验取得的账号和登录会话。 */
    public static void set(UserAccountDO account, String sessionId) {
        BOUND_LOGIN.set(new LoginContext(account, sessionId));
    }

    /** 需要区分设备时同时校验账号和登录会话，禁止将无会话账号当成当前设备。 */
    public static LoginContext requireSession() {
        LoginContext login = BOUND_LOGIN.get();
        if (login == null || login.account == null || login.sessionId == null || login.sessionId.isBlank()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return login;
    }

    /** 仅需要登录会话编号时使用。 */
    public static String requireSessionId() {
        return requireSession().sessionId;
    }

    public UserAccountDO getAccount() {
        return account;
    }

    public String getSessionId() {
        return sessionId;
    }

    /** 必须登录的业务统一使用已认证的用户号。 */
    public static String requireUserId() {
        return require().getUserId();
    }

    /** 获取已登录的正式账号，资料和业务资格由具体操作判断。 */
    public static UserAccountDO requireRegular() {
        UserAccountDO account = require();
        // 游客同样可以处于 NORMAL 状态，按账号类型判断操作资格。
        if (!AccountType.REGULAR.matches(account.getAccountType())) {
            throw new BizException(ErrorCode.GUEST_RESTRICTED);
        }
        return account;
    }

    /** 公开查询允许匿名访问，不能虚构登录用户号。 */
    public static String currentUserId() {
        UserAccountDO viewer = current();
        return viewer == null ? null : viewer.getUserId();
    }

    /**
     * 请求结束时清掉，避免线程复用串号。
     */
    public static void clear() {
        BOUND_LOGIN.remove();
    }

    /**
     * 当前登录账号。公开接口未带凭证时为空。
     *
     * @return 已登录账号。未登录时为空
     */
    public static UserAccountDO current() {
        LoginContext context = BOUND_LOGIN.get();
        return context == null ? null : context.account;
    }

    /**
     * 当前登录账号。没有凭证时拒绝。公开接口用 {@link #current()}。
     *
     * @return 已登录账号
     */
    public static UserAccountDO require() {
        UserAccountDO account = current();
        // 公开接口用 current()。走到这里说明该接口必须登录，空上下文按未登录拒绝。
        if (account == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return account;
    }
}
