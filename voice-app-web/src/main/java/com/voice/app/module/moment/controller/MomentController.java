package com.voice.app.module.moment.controller;

import com.voice.app.module.auth.RequireRegularAccount;
import com.voice.app.module.moment.facade.MomentFacade;
import com.voice.app.module.moment.model.request.CreateMomentCommentDTO;
import com.voice.app.module.moment.model.request.MomentLikeQuery;
import com.voice.app.module.moment.model.request.PublishMomentDTO;
import com.voice.app.module.moment.model.response.MomentCommentListVO;
import com.voice.app.module.moment.model.response.MomentLikeVO;
import com.voice.app.module.moment.model.response.MomentListVO;
import com.voice.app.module.moment.model.response.MomentVO;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.common.api.ApiResponse;
import com.voice.common.api.PageResult;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 客户端动态、点赞和评论。
 *
 * @author scx
 */
@Tag(name = "动态")
@RestController
@RequestMapping("/moments")
public class MomentController {
    /** 客户端动态。 */
    @Resource
    private MomentFacade moments;

    /**
     * 发布动态。有图待审核，纯文字直接完成。
     */
    @RequireRegularAccount
    @Operation(summary = "发布动态", description = "仅限正式账号，游客返回 40316。正文和图片不能都空。有图最多 9 张，发布后待审核，仅作者可见。纯文字直接进入广场。")
    @PostMapping
    public ApiResponse<Void> publish(@Valid @RequestBody PublishMomentDTO request) {
        moments.publish(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 广场。只返回审核完成、作者仍在且未注销的动态。
     */
    @Operation(summary = "广场", description = "不需要登录。query 只有 cursor 和 size。首页不传 cursor。size 缺省 20，最大 50。"
            + "只返回审核完成、作者仍在且未注销的动态。未登录时 liked 为 false，仅正常正式账号作者展示关注入口。游客作者的 followable 为 false。")
    @GetMapping("/square")
    public ApiResponse<MomentListVO> square(@ParameterObject CursorParam query) {
        return ApiResponse.ok(moments.square(query), RequestIds.current());
    }

    /**
     * 关注的人已审核完成的动态。
     */
    @Operation(summary = "关注动态", description = "需要登录。query 只有 cursor 和 size。首页不传 cursor。size 缺省 20，最大 50。"
            + "只返回关注的人已审核完成、且作者未注销的动态。字段与广场相同。作者已关注时 followable 为 false。")
    @GetMapping("/following")
    public ApiResponse<MomentListVO> following(@ParameterObject CursorParam query) {
        return ApiResponse.ok(moments.following(query), RequestIds.current());
    }

    /** 当前登录用户的互关好友动态。 */
    @Operation(summary = "好友动态", description = "仅返回互关好友已审核完成的动态。按最新发布排序，分页字段与广场相同。")
    @PostMapping("/friends")
    public ApiResponse<MomentListVO> friends(@Valid @RequestBody CursorParam query) {
        return ApiResponse.ok(moments.friends(query), RequestIds.current());
    }

    /**
     * 某人可见的动态。
     */
    @Operation(summary = "个人主页动态", description = "需要登录。query 只有 cursor 和 size。首页不传 cursor。size 缺省 20，最大 50。"
            + "仅本人可见上传中的动态。待审和拒绝的图片展示默认动态图。")
    @GetMapping("/profile/{userId}")
    public ApiResponse<MomentListVO> profile(@PathVariable String userId, @ParameterObject CursorParam query) {
        return ApiResponse.ok(moments.profile(userId, query), RequestIds.current());
    }

    /**
     * 已发布动态或本人上传中的动态详情。
     */
    @Operation(summary = "动态详情", description = "需要登录。已删除的动态不返回。带作者 followable。")
    @GetMapping("/{id}")
    public ApiResponse<MomentVO> get(@PathVariable long id) {
        return ApiResponse.ok(moments.get(id), RequestIds.current());
    }

    /**
     * 作者软删。
     */
    @Operation(summary = "删除动态", description = "需要登录。只能删除自己的动态。")
    @PostMapping("/{id}/delete")
    public ApiResponse<Void> delete(@PathVariable long id) {
        moments.delete(id);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 点赞。已赞则成功。
     */
    @RequireRegularAccount
    @Operation(summary = "点赞", description = "仅限正式账号，游客返回 40316。对一条动态最多一赞，重复点赞仍成功。")
    @PostMapping("/{id}/like")
    public ApiResponse<Void> like(@PathVariable long id) {
        moments.like(id);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 取消本人点赞。
     */
    @RequireRegularAccount
    @Operation(summary = "取消点赞", description = "仅限正式账号，游客返回 40316。只能取消自己的赞，未赞过也成功。")
    @PostMapping("/{id}/unlike")
    public ApiResponse<Void> unlike(@PathVariable long id) {
        moments.unlike(id);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 查询已发布动态的点赞名单，已登录游客也可查看。 */
    @Operation(summary = "动态点赞用户列表", description = "需要登录。按最近点赞在前排序，size 缺省 20，最大 50。动态不可见时返回 40400。")
    @PostMapping("/likes")
    public ApiResponse<PageResult<MomentLikeVO>> likes(@Valid @RequestBody MomentLikeQuery query) {
        return ApiResponse.ok(moments.likes(query), RequestIds.current());
    }

    /**
     * 发表评论或回复。回复挂在一级评论下，不再嵌套。
     */
    @RequireRegularAccount
    @Operation(summary = "发表评论", description = "仅限正式账号，游客返回 40316。parentId 为空是一级评论。有值则回复该评论，若点的是回复，仍挂在其所属一级评论下。"
            + "被回复评论必须属于这条动态且未删除。每条评论或回复均计入动态评论总数。")
    @PostMapping("/{id}/comments/create")
    public ApiResponse<Void> addComment(@PathVariable long id, @Valid @RequestBody CreateMomentCommentDTO request) {
        moments.addComment(id, request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 未删除评论列表。
     */
    @Operation(summary = "评论列表", description = "不需要登录。query 只有 cursor 和 size。首页不传 cursor。size 缺省 20，最大 50。"
            + "只返回未删除评论。历史评论和回复不判断拉黑关系，提交时校验互动权限。已删除的动态不返回。")
    @GetMapping("/{id}/comments")
    public ApiResponse<MomentCommentListVO> comments(@PathVariable long id, @ParameterObject CursorParam query) {
        return ApiResponse.ok(moments.comments(id, query), RequestIds.current());
    }

    /**
     * 评论本人或动态作者软删。删一级评论时一并软删其下回复。
     */
    @Operation(summary = "删除评论", description = "需要登录。评论本人或该动态作者可以删除。删一级评论时会同时软删挂在它下面的回复。")
    @PostMapping("/comments/{commentId}/delete")
    public ApiResponse<Void> deleteComment(@PathVariable long commentId) {
        moments.deleteComment(commentId);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
