package com.voice.app.module.user.controller;

import com.voice.app.module.user.facade.UserBlacklistFacade;
import com.voice.app.module.user.model.request.CursorParam;
import com.voice.app.module.user.model.request.UserBlacklistDTO;
import com.voice.app.module.user.model.response.UserBlacklistVO;
import com.voice.common.api.ApiResponse;
import com.voice.common.api.PageResult;
import com.voice.infrastructure.web.RequestIds;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 本人个人黑名单，允许已登录的游客操作。
 *
 * @author scx
 */
@RestController
@RequestMapping("/user/blacklist")
public class UserBlacklistController {
    /** 登录身份及名单展示。 */
    @Resource
    private UserBlacklistFacade facade;

    /** 个人拉黑。 */
    @PostMapping("/add")
    public ApiResponse<Void> add(@Valid @RequestBody UserBlacklistDTO request) {
        facade.add(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 只解除自己发起的拉黑。 */
    @PostMapping("/remove")
    public ApiResponse<Void> remove(@Valid @RequestBody UserBlacklistDTO request) {
        facade.remove(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 本人主动拉黑的用户列表。 */
    @PostMapping("/list")
    public ApiResponse<PageResult<UserBlacklistVO>> list(@Valid @RequestBody CursorParam request) {
        return ApiResponse.ok(facade.list(request), RequestIds.current());
    }
}
