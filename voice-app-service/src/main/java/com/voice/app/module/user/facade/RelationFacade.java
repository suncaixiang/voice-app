package com.voice.app.module.user.facade;

import com.voice.user.service.UserBlacklistService;
import com.voice.app.context.LoginContext;
import com.voice.app.module.user.assembler.RelationAssembler;
import com.voice.app.module.user.model.request.FollowUserDTO;
import com.voice.app.module.user.model.request.RedDotReadDTO;
import com.voice.app.module.user.model.request.UserRelationQuery;
import com.voice.app.module.user.model.response.RedDotVO;
import com.voice.app.module.user.model.response.RelationListVO;
import com.voice.app.module.user.model.response.RelationStatusVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.user.enums.RedDotType;
import com.voice.user.service.RedDotService;
import com.voice.user.model.RelationListQuery;
import com.voice.user.model.RelationListResult;
import com.voice.user.model.RelationMember;
import com.voice.user.service.UserRelationService;
import com.voice.user.service.UserPresenceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 客户端关注、移除粉丝、名单和红点。规则在 Core。
 *
 * @author scx
 */
@Service
public class RelationFacade {
    /** 个人拉黑与双向互动权限。 */
    @jakarta.annotation.Resource
    private UserBlacklistService blacklist;

    /** 关注。 */
    @Resource
    private UserRelationService relations;
    /** 红点。 */
    @Resource
    private RedDotService redDotService;
    /** 当前登录人可见的头像地址。 */
    @Resource
    private AvatarUrls avatars;
    /** 本页是否在线。 */
    @Resource
    private UserPresenceService presence;

    /**
     * 关注对方。发起者取登录上下文的 8 位号。自己的号和对方相同则直接拒绝，不进 Core。
     *
     * @param request 对方 8 位用户号
     */
    public void follow(FollowUserDTO request) {
        String viewer = LoginContext.requireUserId();
        relations.follow(viewer, otherUser(viewer, request));
    }

    /**
     * 取消关注。发起者取登录上下文的 8 位号。没有关注过也成功。
     *
     * @param request 对方 8 位用户号
     */
    public void unfollow(FollowUserDTO request) {
        // 发起者取登录上下文的 8 位号，对方用请求里的号。没有关注过也成功。
        relations.unfollow(LoginContext.requireUserId(), request.userId());
    }

    /**
     * 移除粉丝。发起者取登录上下文的 8 位号。对方不是粉丝也成功。
     *
     * @param request 对方 8 位用户号
     */
    public void removeFollower(FollowUserDTO request) {
        String viewer = LoginContext.requireUserId();
        relations.removeFollower(viewer, otherUser(viewer, request));
    }

    /**
     * 登录者看对方的关系。登录者主键交给 Core，对方用 8 位号。
     *
     * @param userId 对方 8 位用户号
     * @return 0 无、1 已关注、2 被关注、3 好友
     */
    public RelationStatusVO relation(String userId) {
        var state = blacklist.state(LoginContext.requireUserId(), userId);
        return new RelationStatusVO(state.relation().code(), state.blockedByMe(), state.restricted());
    }

    /**
     * 本人关注名单。只查当前登录账号，不接受别人的 userId。
     *
     * @param query 可选关键词、游标和条数
     * @return 本页、下一页游标和关注红点
     */
    public RelationListVO following(UserRelationQuery query) {
        return list(relations.listFollowing(listQuery(query)));
    }

    /**
     * 本人粉丝名单。只查当前登录账号。
     *
     * @param query 可选关键词、游标和条数
     * @return 本页、下一页游标和粉丝红点
     */
    public RelationListVO follower(UserRelationQuery query) {
        return list(relations.listFollower(listQuery(query)));
    }

    /**
     * 本人好友名单。只查当前登录账号。
     *
     * @param query 可选关键词、游标和条数
     * @return 本页、下一页游标和好友红点
     */
    public RelationListVO friend(UserRelationQuery query) {
        return list(relations.listFriend(listQuery(query)));
    }

    /**
     * 当前账号三类红点。
     */
    public List<RedDotVO> redDots() {
        return RelationAssembler.redDots(redDotService.list(LoginContext.requireUserId()));
    }

    /**
     * 已读一类红点。版本必须是数字且不超过最新版本。
     */
    public void read(RedDotReadDTO request) {
        RedDotType type = RedDotType.of(request.type());
        // 未知类型不交给 Core，避免写成无法已读的红点。
        if (type == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "红点类型不正确");
        }
        // 版本先转成长整型。数字不合法或超过最新版本由 Core 拒绝。
        redDotService.markRead(LoginContext.requireUserId(), type, version(request.readVersion()));
    }

    /**
     * 本页在线状态一次查出。
     */
    private RelationListVO list(RelationListResult result) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        // 空页没有人可查在线。
        if (result.getPage() != null && result.getPage().items() != null) {
            for (RelationMember member : result.getPage().items()) {
                // 没有用户号问不了在线，跳过，避免把 null 当键。
                if (member.getUserId() != null) {
                    ids.add(member.getUserId());
                }
            }
        }
        // 本页是否在线一次查出，不循环问 Presence。
        Map<String, Boolean> online = presence.batchIsOnline(ids);
        var members = result.getPage() == null ? null : result.getPage().items();
        return RelationAssembler.list(result, online, avatars.forPage(members == null ? java.util.List.of() : members,
                RelationMember::getUserId, RelationMember::getAvatarKey));
    }

    /**
     * 名单只查当前登录账号，不接受别人的 userId。
     */
    private static RelationListQuery listQuery(UserRelationQuery query) {
        // 未提供分页对象时使用 Core 默认页大小。
        RelationListQuery condition = query == null ? new RelationListQuery() : query.clone(RelationListQuery.class);
        // 名单只允许查询登录人自己的关系。
        condition.setUserId(LoginContext.requireUserId());
        return condition;
    }

    /**
     * 客户端版本是字符串，转成长整型再交给 Core。
     */
    private static long version(String raw) {
        // 空串不能交给 parseLong，否则和格式错误混成同一种异常。
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "已读版本不正确");
        }
        try {
            return Long.parseLong(raw.strip());
        } catch (NumberFormatException ex) {
            // 非数字按参数错误。超过最新版本仍由 Core 拒绝。
            throw new BizException(ErrorCode.BAD_REQUEST, "已读版本不正确", ex);
        }
    }

    /** 关注和移除粉丝均不允许把自己作为目标。 */
    private static String otherUser(String viewer, FollowUserDTO request) {
        String target = request.userId().strip();
        if (target.equals(viewer)) {
            throw new BizException(ErrorCode.CANNOT_FOLLOW_SELF);
        }
        return target;
    }
}
