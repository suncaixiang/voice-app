package com.voice.app.module.user.controller;

import com.voice.app.module.auth.RequireRegularAccount;
import com.voice.app.module.user.facade.RelationFacade;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.app.module.user.model.request.FollowUserDTO;
import com.voice.app.module.user.model.response.RelationListVO;
import com.voice.app.module.user.model.response.RelationStatusVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 关注、取关、移除粉丝、名单。名单只有本人能看。
 *
 * @author scx
 */
@Tag(name = "关注")
@RestController
@RequestMapping("/user")
public class UserRelationController {
    /** 关注。 */
    @Resource
    private RelationFacade relations;

    /**
     * 关注对方。已关注仍成功。
     */
    @RequireRegularAccount
    @Operation(summary = "关注", description = "仅限正式账号，游客返回 40316。userId 是对方 8 位号。已关注仍成功。"
            + "双方都必须是正常正式账号。不能关注自己。对方不存在或已注销返回 404。"
            + "对方是游客、已封禁或资料未完成返回 40306。自己资料未完成返回 40310。"
            + "关注满返回 40307。将成好友且己方或对方好友已满返回 40308 / 40309。")
    @PostMapping("/follow")
    public ApiResponse<Void> follow(@Valid @RequestBody FollowUserDTO request) {
        relations.follow(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 取消关注。没有关系仍成功。
     */
    @RequireRegularAccount
    @Operation(summary = "取消关注", description = "仅限正式账号，游客返回 40316。没有关注过也成功。封禁或注销后仍可取消。不通知对方。")
    @PostMapping("/unfollow")
    public ApiResponse<Void> unfollow(@Valid @RequestBody FollowUserDTO request) {
        relations.unfollow(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 移除粉丝。对方不是粉丝仍成功。
     */
    @RequireRegularAccount
    @Operation(summary = "移除粉丝", description = "仅限正式账号，游客返回 40316。删掉对方指向自己的关注边。对方不是粉丝也成功。"
            + "自己封禁或资料未完成仍可调用。对方已注销仍可删边。不通知对方。不能移除自己。")
    @PostMapping("/remove-follower")
    public ApiResponse<Void> removeFollower(@Valid @RequestBody FollowUserDTO request) {
        relations.removeFollower(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 登录者看对方的关系。
     */
    @Operation(summary = "两人关系", description = "需要登录。返回登录者看对方的关系：0 无、1 已关注、2 被关注、3 好友。")
    @GetMapping("/relation")
    public ApiResponse<RelationStatusVO> relation(@RequestParam String userId) {
        return ApiResponse.ok(relations.relation(userId), RequestIds.current());
    }

    /**
     * 本人关注名单。不要带别人的 userId。
     */
    @Operation(summary = "我的关注", description = "需要登录。只返回当前登录用户自己的关注名单。query 只有 cursor 和 size。"
            + "成功不自动已读。展示后再 POST /red-dot/read。")
    @GetMapping("/following")
    public ApiResponse<RelationListVO> following(@ParameterObject CursorParam query) {
        return ApiResponse.ok(relations.following(query), RequestIds.current());
    }

    /**
     * 本人粉丝名单。
     */
    @Operation(summary = "我的粉丝", description = "需要登录。只返回当前登录用户自己的粉丝名单。不要带别人的 userId。")
    @GetMapping("/follower")
    public ApiResponse<RelationListVO> follower(@ParameterObject CursorParam query) {
        return ApiResponse.ok(relations.follower(query), RequestIds.current());
    }

    /**
     * 本人好友名单。
     */
    @Operation(summary = "我的好友", description = "需要登录。只返回当前登录用户自己的好友名单。不要带别人的 userId。")
    @GetMapping("/friend")
    public ApiResponse<RelationListVO> friend(@ParameterObject CursorParam query) {
        return ApiResponse.ok(relations.friend(query), RequestIds.current());
    }
}
