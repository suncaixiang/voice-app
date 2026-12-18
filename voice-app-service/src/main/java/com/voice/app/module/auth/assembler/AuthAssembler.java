package com.voice.app.module.auth.assembler;

import com.voice.app.module.auth.model.response.AccountVO;
import com.voice.app.module.auth.model.response.LoginVO;
import com.voice.app.module.auth.model.response.RefreshVO;
import com.voice.app.module.user.model.response.RedDotVO;
import com.voice.app.module.user.model.response.UserStatisticsVO;
import com.voice.user.bo.LoginResultBO;
import com.voice.user.model.dto.RefreshResult;
import com.voice.user.dataobject.UserAccountDO;

import java.util.List;

/**
 * 把业务结果转换成客户端响应。
 *
 * @author scx
 */
public final class AuthAssembler {
    private AuthAssembler() {
    }

    /**
     * 登录凭证和账号。Bearer 由接口层补上。
     */
    public static LoginVO login(LoginResultBO issued, AccountVO account) {
        // 凭证类型协议固定 Bearer。账号用调用方已换成客户端模型的那份，注册设备和 IP 不从 issued 带出。
        return new LoginVO(
                "Bearer",
                issued.accessToken(),
                issued.refreshToken(),
                issued.expiresIn(),
                issued.refreshExpiresIn(),
                issued.expireAt(),
                account,
                issued.suggestedCountryCode());
    }

    /**
     * 轮换后的凭证。Bearer 由接口层补上。
     */
    public static RefreshVO refresh(RefreshResult issued) {
        return new RefreshVO("Bearer", issued.accessToken(), issued.refreshToken(), issued.expiresIn(), issued.refreshExpiresIn());
    }

    /**
     * 组装客户端看到的账号。online 来自 Redis 有效连接。
     */
    public static AccountVO account(UserAccountDO account, String avatarUrl, String backgroundUrl, boolean online) {
        // 只给基础资料的调用方不带统计、关系和红点，序列化时这三项不会出现。
        return account(account, avatarUrl, backgroundUrl, online, null, null, null);
    }

    /**
     * 自己的个人中心或别人主页。红点和上限只在自己的中心带上。
     */
    public static AccountVO account(UserAccountDO account, String avatarUrl, String backgroundUrl, boolean online,
                                    UserStatisticsVO statistics, Integer relationStatus, List<RedDotVO> redDots) {
        // 内部主键、注册设备、注册 IP 和各时间点不给客户端。头像和背景用调用方算好的地址。
        return new AccountVO(
                account.getUserId(),
                account.getAccountType(),
                account.getStatus(),
                account.getLoginMethod(),
                account.getNickname(),
                account.getIntroduction(),
                avatarUrl,
                backgroundUrl,
                account.getGender(),
                account.getBirthDate(),
                account.getCountryCode(),
                online,
                statistics,
                relationStatus,
                redDots);
    }
}
