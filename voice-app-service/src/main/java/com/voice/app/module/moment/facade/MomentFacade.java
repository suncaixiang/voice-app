package com.voice.app.module.moment.facade;

import com.voice.user.service.UserBlacklistService;
import com.voice.app.module.user.facade.AvatarUrls;

import com.voice.app.context.LoginContext;
import com.voice.app.module.moment.model.request.CreateMomentCommentDTO;
import com.voice.app.module.moment.model.request.MomentLikeQuery;
import com.voice.app.module.moment.model.request.PublishMomentDTO;
import com.voice.app.module.moment.model.response.MomentCommentListVO;
import com.voice.app.module.moment.model.response.MomentCommentVO;
import com.voice.app.module.moment.model.response.MomentLikeVO;
import com.voice.app.module.moment.model.response.MomentListVO;
import com.voice.app.module.moment.model.response.MomentVO;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.common.api.PageResult;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.model.MomentCommentView;
import com.voice.user.model.MomentLikeView;
import com.voice.user.model.MomentQuery;
import com.voice.user.model.MomentView;
import com.voice.user.model.command.CreateMomentCommentCommand;
import com.voice.user.model.command.PublishMomentCommand;
import com.voice.user.service.MomentService;
import com.voice.user.service.UserPresenceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 客户端动态。规则在 Core，这里补上展示地址和当前登录人。
 *
 * @author scx
 */
@Service
public class MomentFacade {
    /** 个人拉黑与双向互动权限。 */
    @jakarta.annotation.Resource
    private UserBlacklistService blacklist;

    /** 动态规则。 */
    @Resource
    private MomentService moments;
    /** 对象键拼公开地址。 */
    @Resource
    private MediaStorageService storage;
    /** 按当前查看人批量选择头像地址。 */
    @Resource
    private AvatarUrls avatars;
    /** 本页作者是否在线。一次批量查询。 */
    @Resource
    private UserPresenceService presence;

    /**
     * 发布一条动态。
     */
    public void publish(PublishMomentDTO request) {
        // 空请求仍由 Core 判定正文与图片是否同时为空，作者只取当前登录。
        PublishMomentCommand command = request == null ? new PublishMomentCommand() : request.clone(PublishMomentCommand.class);
        command.setUserId(LoginContext.requireUserId());
        moments.publish(command);
    }

    /**
     * 广场。允许匿名查看，未登录时仅为正常正式账号作者展示关注入口。
     */
    public MomentListVO square(CursorParam query) {
        return convert(moments.square(listQuery(query)));
    }

    /**
     * 关注的人已审核完成的动态。
     */
    public MomentListVO following(CursorParam query) {
        return convert(moments.following(listQuery(query)));
    }

    /** 使用当前登录人的互关关系查询好友动态。 */
    public MomentListVO friends(CursorParam query) {
        return convert(moments.friends(listQuery(query)));
    }

    /**
     * 某人可见的动态，仅本人含上传中。
     */
    public MomentListVO profile(String userId, CursorParam query) {
        return convert(moments.profile(userId, listQuery(query)));
    }

    /**
     * 已发布动态或本人上传中的动态详情。
     */
    public MomentVO get(long id) {
        var viewer = LoginContext.current();
        return convert(List.of(moments.get(id, viewer == null ? null : viewer.getUserId(),
                viewer == null ? null : viewer.getStatus()))).get(0);
    }

    /**
     * 作者软删。
     */
    public void delete(long id) {
        moments.deleteByAuthor(id, LoginContext.requireUserId());
    }

    /**
     * 点赞。已赞则成功。
     */
    public void like(long id) {
        moments.like(id, LoginContext.requireUserId());
    }

    /**
     * 取消本人点赞。未赞则成功。
     */
    public void unlike(long id) {
        moments.unlike(id, LoginContext.requireUserId());
    }

    /** 已登录用户可查看点赞名单，头像沿用动态评论的批量展示规则。 */
    public PageResult<MomentLikeVO> likes(MomentLikeQuery query) {
        var page = moments.likes(query.getMomentId(), query.getCursor(), query.getSize());
        // 头像预览身份仅由 AvatarUrls 从登录上下文取得，不能由请求指定。
        var urls = avatars.forPage(page.items(), MomentLikeView::userId, MomentLikeView::avatarKey);
        var items = page.items().stream().map(item -> MomentAssembler.likeView(item, urls.apply(item))).toList();
        return new PageResult<>(items, page.nextCursor());
    }

    /**
     * 发表评论或回复。回复挂在一级评论下，不再嵌套。
     */
    public void addComment(long momentId, CreateMomentCommentDTO request) {
        CreateMomentCommentCommand command = request.clone(CreateMomentCommentCommand.class);
        // 评论作者及所属动态由登录上下文和已解析的业务参数确定。
        command.setUserId(LoginContext.requireUserId());
        command.setMomentId(momentId);
        moments.addComment(command);
    }

    /**
     * 未删除评论。已删帖不返回。
     */
    public MomentCommentListVO comments(long momentId, CursorParam query) {
        String cursor = query == null ? null : query.getCursor();
        Integer size = query == null ? null : query.getSize();
        PageResult<MomentCommentView> result = moments.comments(momentId, cursor, size);
        var restricted = blacklist.restrictedUsers(LoginContext.currentUserId(),
                result.items().stream().map(MomentCommentView::getUserId).distinct().toList());
        var urls = avatars.forPage(result.items(), MomentCommentView::getUserId, MomentCommentView::getAvatarKey);
        List<MomentCommentVO> items = new ArrayList<>(result.items().size());
        for (MomentCommentView item : result.items()) {
            // 状态、删除时间和删除人留给运营。动态主键请求里已经有，不重复回传。
            items.add(MomentAssembler.commentView(item, urls.apply(item), restricted.contains(item.getUserId())));
        }
        return new MomentCommentListVO(items, result.nextCursor());
    }

    /**
     * 评论本人或动态作者可删。删一级评论时一并软删其下回复。
     */
    public void deleteComment(long commentId) {
        moments.deleteCommentByApp(commentId, LoginContext.requireUserId());
    }

    /**
     * 带上当前登录人，用来填 liked 和能否关注。
     */
    private MomentQuery listQuery(CursorParam query) {
        // 未提供分页对象时使用 Core 默认页大小。
        MomentQuery condition = query == null ? new MomentQuery() : query.clone(MomentQuery.class);
        // 作者筛选由个人主页单独传入，查看人只取登录上下文。
        condition.setUserId(null);
        var viewer = LoginContext.current();
        // 只使用认证后的账号，客户端无法决定查看者身份或资格。
        condition.setViewerUserId(viewer == null ? null : viewer.getUserId());
        condition.setViewerStatus(viewer == null ? null : viewer.getStatus());
        return condition;
    }

    /**
     * 把 Core 的一页动态转成客户端模型。
     */
    private MomentListVO convert(PageResult<MomentView> result) {
        return new MomentListVO(convert(result.items()), result.nextCursor());
    }

    /**
     * 本页作者主键一次查在线。Redis 失败向上抛，不准把全员标成离线。
     */
    private List<MomentVO> convert(List<MomentView> items) {
        LinkedHashSet<String> authorIds = new LinkedHashSet<>();
        for (MomentView item : items) {
            // 没有作者号就问不了在线，跳过，避免把 null 当键。
            if (item.getUserId() != null) {
                authorIds.add(item.getUserId());
            }
        }
        String viewer = LoginContext.currentUserId();
        var restricted = blacklist.restrictedUsers(viewer, authorIds);
        authorIds.removeAll(restricted);
        Map<String, Boolean> online = viewer == null || authorIds.isEmpty() ? Map.of() : presence.batchIsOnline(authorIds);
        var urls = avatars.forPage(items, MomentView::getUserId, MomentView::getAvatarKey);
        List<MomentVO> views = new ArrayList<>(items.size());
        for (MomentView item : items) {
            // 匿名和受限用户都不能获取在线状态。
            boolean limited = item.getUserId() != null && restricted.contains(item.getUserId());
            Boolean visible = viewer == null || limited ? null : Boolean.TRUE.equals(online.get(item.getUserId()));
            views.add(MomentAssembler.view(item, visible, limited, urls.apply(item), storage::publicUrl));
        }
        return views;
    }
}
