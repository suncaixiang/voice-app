package com.voice.app.module.user.controller;

import com.voice.app.module.auth.model.response.AccountVO;
import com.voice.app.module.user.facade.UserFacade;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.app.module.user.model.response.OnlineUserListVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户公开资料与全站在线用户列表。
 *
 * @author scx
 */
@Tag(name = "用户")
@RestController
@RequestMapping("/user")
public class UserAccountController {
    /** 绑定查看人并组装公开资料。 */
    @Resource
    private UserFacade users;

    /** 查询全站在线用户。仅要求登录，不依赖房间会话。 */
    @Operation(summary = "全站在线用户列表", description = "登录后可查，包括未进房的在线用户，排除自己、封禁和注销账号。"
            + "按最近上线顺序倒序，心跳续期不改变位置。首页不传 cursor，size 缺省 20、最大 50。"
            + "只用 nextCursor 判断翻页是否结束。followable 为 true 时展示关注按钮。")
    @PostMapping("/online")
    public ApiResponse<OnlineUserListVO> online(@Valid @RequestBody CursorParam query) {
        return ApiResponse.ok(users.online(query), RequestIds.current());
    }

    /**
     * 按 8 位用户号看别人的账号。没有动态也可以查。
     */
    @Operation(summary = "别人的账号", description = "需登录，游客可访问。按 8 位用户号返回已公开资料和是否在线。"
            + "没有该用户、已注销或双方任一方拉黑返回 40400。Redis 失败返回 50301，不会把人标成离线。"
            + "头像和背景图是已公开的图。")
    @GetMapping("/account/{userId}")
    public ApiResponse<AccountVO> account(@PathVariable String userId) {
        return ApiResponse.ok(users.account(userId), RequestIds.current());
    }
}
