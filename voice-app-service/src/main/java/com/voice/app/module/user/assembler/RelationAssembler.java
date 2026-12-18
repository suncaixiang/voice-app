package com.voice.app.module.user.assembler;

import com.voice.app.module.user.model.response.RedDotVO;
import com.voice.app.module.user.model.response.RelationListVO;
import com.voice.app.module.user.model.response.RelationUserVO;
import com.voice.app.module.user.model.response.UserStatisticsVO;
import com.voice.user.model.RedDotSnapshot;
import com.voice.user.enums.UserRelationStatus;
import com.voice.user.model.RelationListResult;
import com.voice.user.model.RelationMember;
import com.voice.user.model.UserStatisticsView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 关注、红点和统计转成客户端模型。版本写成字符串。
 *
 * @author scx
 */
public final class RelationAssembler {
    private RelationAssembler() {
    }

    /**
     * 三个数量。带上限时给自己的个人中心。
     */
    public static UserStatisticsVO statistics(UserStatisticsView view, boolean withLimits) {
        // 别人主页不带上限，避免把额度下发给看别人的人。没有统计时数量按 0。
        if (view == null) {
            return new UserStatisticsVO(0, 0L, 0, withLimits ? 0 : null, withLimits ? 0 : null);
        }
        return new UserStatisticsVO(
                view.getFollowingCount(),
                view.getFollowerCount(),
                view.getFriendCount(),
                withLimits ? view.getFollowingLimit() : null,
                withLimits ? view.getFriendLimit() : null);
    }

    /**
     * 一类红点。
     */
    public static RedDotVO redDot(RedDotSnapshot snapshot) {
        // 没有快照或类型时不造空红点，名单可以不带这一类。
        if (snapshot == null || snapshot.getType() == null) {
            return null;
        }
        // 版本用字符串传，避免长整型在客户端丢精度。
        return new RedDotVO(
                snapshot.getType().name(),
                snapshot.hasRedDot(),
                Long.toString(snapshot.getLatestVersion()),
                Long.toString(snapshot.getReadVersion()),
                snapshot.unreadCount());
    }

    /**
     * 三类红点。
     */
    public static List<RedDotVO> redDots(List<RedDotSnapshot> snapshots) {
        // 没有列表时返回空，调用方不必再判 null。
        if (snapshots == null) {
            return List.of();
        }
        List<RedDotVO> items = new ArrayList<>(snapshots.size());
        for (RedDotSnapshot snapshot : snapshots) {
            RedDotVO item = redDot(snapshot);
            // 类型缺失的条目丢掉，避免客户端收到 type 为空的红点。
            if (item != null) {
                items.add(item);
            }
        }
        return items;
    }

    /**
     * 本人名单页。
     */
    public static RelationListVO list(RelationListResult result, Map<String, Boolean> online, UrlLookup urls) {
        List<RelationUserVO> items = new ArrayList<>();
        // 空页仍要带回红点，但没有成员时不造用户。
        if (result.getPage() != null && result.getPage().items() != null) {
            for (RelationMember member : result.getPage().items()) {
                // 在线缺席按离线，避免把 null 交给客户端。
                items.add(user(member, Boolean.TRUE.equals(online.get(member.getUserId())),
                        urls.url(member.getAvatarKey())));
            }
        }
        // 没有分页对象时下一页游标为空，表示没有更多。
        String next = result.getPage() == null ? null : result.getPage().nextCursor();
        return new RelationListVO(items, next, redDot(result.getRedDot()));
    }

    /**
     * 名单上的一个人。
     */
    public static RelationUserVO user(RelationMember member, boolean online, String avatarUrl) {
        return new RelationUserVO(
                member.getUserId(),
                member.getNickname(),
                avatarUrl,
                online,
                code(member.getRelationStatus()),
                member.getRelationCreatedAt());
    }

    /**
     * 关系数字码。
     */
    public static int code(UserRelationStatus status) {
        // 没有关系状态时按无关系，客户端只认 0 到 3。
        return status == null ? UserRelationStatus.NONE.code() : status.code();
    }

    /**
     * 对象键换成公开地址。
     *
     * @author scx
     */
    @FunctionalInterface
    public interface UrlLookup {
        /**
         * 按对象键拼地址。
         */
        String url(String objectKey);
    }
}
