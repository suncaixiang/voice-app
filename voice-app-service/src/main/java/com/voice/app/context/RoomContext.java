package com.voice.app.context;

import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.room.enums.RoomRole;
import com.voice.room.model.RoomSessionView;
import com.voice.room.model.command.RoomSessionCommand;

/**
 * 仅在通过房间会话校验的请求内可用。房间号和身份来自 Redis。
 *
 * @author scx
 */
public final class RoomContext {
    /** 请求结束或转入异步时清理，避免线程复用串号。 */
    private static final ThreadLocal<RoomContext> CURRENT = new ThreadLocal<>();
    /** 由认证账号和已确认的房间会话组成的操作人。 */
    private final RoomSessionCommand operator;
    /** 校验时的实时房间身份。 */
    private final RoomRole role;

    /** 绑定服务端确认过的房间和身份。 */
    public RoomContext(RoomSessionCommand operator, RoomRole role) {
        this.operator = operator;
        this.role = role;
    }

    /** 使用发起校验时的登录快照，只接受 Core 确认后的房间号、会话与角色。 */
    public static RoomContext confirmed(RoomSessionCommand login, RoomSessionView session) {
        // 两个会话编号来自不同生命周期，不能互相替代。
        RoomSessionCommand operator = new RoomSessionCommand(session.roomNo(), login.userId(), login.loginSessionId(),
                session.sessionId(), login.accountType(), login.status());
        return new RoomContext(operator, session.roomRole());
    }

    /** 房内写入只能由通过本房校验的操作人发起。 */
    public static RoomSessionCommand requireOperator(String roomNo) {
        return require(roomNo).getOperator();
    }

    /** 仅在身份权限校验通过后写入。 */
    public static void set(RoomContext context) {
        CURRENT.set(context);
    }

    /** 请求线程结束处理时释放。 */
    public static void clear() {
        CURRENT.remove();
    }

    /** 未通过拦截器的调用不能访问房间内业务。 */
    public static RoomContext require() {
        RoomContext context = CURRENT.get();
        if (context == null) {
            throw new BizException(ErrorCode.ROOM_NOT_JOINED);
        }
        return context;
    }

    /** 仍接收房间号的接口必须核对目标房间，防止拿本房权限操作其他房。 */
    public static RoomContext require(String roomNo) {
        RoomContext context = require();
        // 用户可能刚切房，旧页面提交的房间号不能沿用新房间的权限。
        if (roomNo != null && !context.getRoomNo().equals(roomNo)) {
            throw new BizException(ErrorCode.ROOM_SESSION_MISMATCH);
        }
        return context;
    }

    public String getRoomNo() {
        return operator.roomNo();
    }

    public String getUserId() {
        return operator.userId();
    }

    public RoomRole getRoomRole() {
        return role;
    }

    public RoomSessionCommand getOperator() {
        return operator;
    }
}
