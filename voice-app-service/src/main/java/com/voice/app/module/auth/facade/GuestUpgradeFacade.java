package com.voice.app.module.auth.facade;

import com.voice.app.context.ClientContext;
import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.model.request.GuestUpgradeDTO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.room.service.RoomSessionService;
import com.voice.user.enums.AccountType;
import com.voice.user.enums.LoginMethod;
import com.voice.user.model.command.GuestUpgradeCommand;
import com.voice.user.service.GuestUpgradeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 绑定当前游客登录信息，协调账号转正和房间退出。
 *
 * @author scx
 */
@Service
public class GuestUpgradeFacade {
    /** 在确认可转正后执行退房和账号更新。 */
    @Resource
    private GuestUpgradeService upgrades;
    /** 按原登录编号退出，避免影响其他会话。 */
    @Resource
    private RoomSessionService rooms;

    /** 正式用户不能通过转正入口绑定平台或切换账号。 */
    public void upgrade(GuestUpgradeDTO request, String ip) {
        var login = LoginContext.requireSession();
        var user = login.getAccount();
        if (!AccountType.GUEST.matches(user.getAccountType())) {
            throw new BizException(ErrorCode.CONFLICT);
        }
        var command = new GuestUpgradeCommand(user.getUserId(), login.getSessionId(), LoginMethod.parse(request.method()),
                request.identityToken(), ClientContext.stamp(), ip);
        upgrades.upgrade(command, rooms::leaveByLoginSession);
    }
}
