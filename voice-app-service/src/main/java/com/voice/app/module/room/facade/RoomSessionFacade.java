package com.voice.app.module.room.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.context.RoomContext;
import com.voice.app.module.room.assembler.RoomMemberAssembler;
import com.voice.app.module.room.model.request.JoinRoomDTO;
import com.voice.app.module.room.model.request.RoomSessionDTO;
import com.voice.app.module.room.model.response.RoomSessionVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.room.model.command.RoomSessionCommand;
import com.voice.room.service.RoomSessionService;
import com.voice.user.dataobject.UserAccountDO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 绑定登录会话，处理进房、确认、续签、退出和会话校验。
 *
 * @author scx
 */
@Service
public class RoomSessionFacade {
    /** 进退房和会话校验。 */
    @Resource
    private RoomSessionService sessionService;

    /** 请求头只提供房间会话，房间号和角色以服务端校验结果为准。 */
    public RoomContext requireSession(String sessionId) {
        // 拦截器尚未解析请求体，由登录账号和会话编号定位当前房间。
        RoomSessionCommand login = command(null, sessionId);
        return RoomContext.confirmed(login, sessionService.requireSession(login));
    }

    /**
     * 申请进房。连接声网成功后再确认。
     *
     * @param request 7 位房间号
     * @return 会话和听众凭证
     */
    public RoomSessionVO join(JoinRoomDTO request, String sessionId, String requestId) {
        // 进房重试编号会参与 Redis 键拼接，限制长度并拒绝空白值。
        if (requestId != null && (requestId.isBlank() || requestId.length() > 128)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "进房请求编号不正确");
        }
        // 密码仅随本次进房申请传递，不写入会话上下文。
        RoomSessionCommand operator = command(request.roomNo(), sessionId);
        return RoomMemberAssembler.session(sessionService.join(operator, requestId, request.password()));
    }

    /**
     * 确认当前会话并计入在线人数。
     *
     * @param request 房间号
     * @param sessionId 房间会话请求头
     * @return 已确认的会话
     */
    public RoomSessionVO confirm(RoomSessionDTO request, String sessionId) {
        // 首次确认时用户尚未计入在线名单，由脚本核对待确认会话。
        return RoomMemberAssembler.session(sessionService.confirm(command(
                request == null ? null : request.roomNo(),
                requireId(sessionId))));
    }

    /**
     * 退出指定会话。重复退出无副作用。
     *
     * @param request 房间号
     * @param sessionId 房间会话请求头
     */
    public void leave(RoomSessionDTO request, String sessionId) {
        // 保留请求原有的会话编号，避免迟到的退房请求退出新会话。
        sessionService.leave(command(
                request == null ? null : request.roomNo(),
                requireId(sessionId)));
    }

    /**
     * 查询当前登录会话已确认的房间。
     *
     * @return 会话。没有则为空
     */
    public RoomSessionVO current() {
        // 恢复浮窗时客户端可能已丢失房间会话，只按当前登录会话查询。
        return RoomMemberAssembler.session(sessionService.current(command(null, null)));
    }

    /** 确认和退出允许待确认会话，仍需提供有效格式的请求头。 */
    private static String requireId(String sessionId) {
        if (sessionId == null || sessionId.isBlank() || sessionId.length() > 64) {
            throw new BizException(ErrorCode.BAD_REQUEST, "房间会话编号不正确");
        }
        return sessionId;
    }

    /**
     * 登录会话只取过滤器校验后的值，客户端只可指定房间会话。
     */
    private RoomSessionCommand command(String roomNo, String sessionId) {
        LoginContext login = LoginContext.requireSession();
        UserAccountDO user = login.getAccount();
        return new RoomSessionCommand(
                roomNo,
                user.getUserId(),
                login.getSessionId(),
                sessionId,
                user.getAccountType(),
                user.getStatus());
    }
}
