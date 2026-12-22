package com.voice.app.module.room;

import com.voice.app.context.RoomContext;
import com.voice.room.enums.RoomRole;
import com.voice.user.enums.AccountType;
import com.voice.app.module.room.facade.RoomSessionFacade;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 登录过滤器之后校验房间会话。普通登录接口不读取房间状态。
 *
 * @author scx
 */
@Component
public class RoomSessionInterceptor implements AsyncHandlerInterceptor {
    /** 从登录上下文取得可信账号并校验 Redis 会话。 */
    @Resource
    private RoomSessionFacade sessions;

    /** 类和方法的限制同时生效，角色校验通过后才写入请求上下文。 */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        RoomContext.clear();
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        // 生命周期接口有独立的会话规则，未标注时由业务处理。
        RequireRoomSession typeRule = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequireRoomSession.class);
        RequireRoomSession methodRule = method.getMethodAnnotation(RequireRoomSession.class);
        if (typeRule == null && methodRule == null) {
            return true;
        }
        // 仅查询一次会话，方法上的限制不能放宽类上的限制。
        RoomContext context = sessions.requireSession(sessionId(request));
        check(typeRule, context);
        check(methodRule, context);
        RoomContext.set(context);
        return true;
    }

    /** 账号类型和房间身份分别检查，避免游客被特殊身份放行。 */
    private static void check(RequireRoomSession rule, RoomContext context) {
        if (rule == null) {
            return;
        }
        // 房间角色可能高于普通成员，禁止游客时还需独立核对账号类型。
        boolean guest = context.getRoomRole() == RoomRole.GUEST || AccountType.GUEST.matches(context.getOperator().accountType());
        if (!rule.allowGuest() && guest) {
            throw new BizException(ErrorCode.GUEST_RESTRICTED);
        }
        if (rule.roles().length > 0 && !Arrays.asList(rule.roles()).contains(context.getRoomRole())) {
            throw new BizException(ErrorCode.ROOM_PERMISSION_DENIED);
        }
    }

    /** 拒绝重复请求头，避免代理与应用取到不同的会话编号。 */
    private static String sessionId(HttpServletRequest request) {
        // 读取全部同名请求头，避免只取第一个值时漏掉冲突的会话编号。
        List<String> headers = Collections.list(request.getHeaders(RequireRoomSession.HEADER));
        if (headers.size() != 1 || headers.getFirst().isBlank() || headers.getFirst().length() > 64) {
            throw new BizException(ErrorCode.BAD_REQUEST, "缺少或无效的房间会话编号");
        }
        return headers.getFirst();
    }

    /** 正常响应和异常响应都要清理当前线程的房间信息。 */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        RoomContext.clear();
    }

    /** 异步请求交还原线程时立即清理，避免下一次请求复用旧身份。 */
    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler) {
        RoomContext.clear();
    }
}
