package com.voice.app.module.auth.controller;

import com.voice.app.module.auth.RequireRegularAccount;
import com.voice.app.module.auth.facade.AccountIdentityFacade;
import com.voice.app.module.auth.model.request.IdentityBindDTO;
import com.voice.app.module.auth.model.request.IdentityListDTO;
import com.voice.app.module.auth.model.request.IdentityUnbindDTO;
import com.voice.app.module.auth.model.response.IdentityVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 正式账号管理 Google、Facebook 和 Apple 登录方式。
 *
 * @author scx
 */
@RestController
@RequestMapping("/auth/identity")
@RequireRegularAccount
@Tag(name = "第三方账号管理")
public class AccountIdentityController {
    /** 绑定状态和本人操作。 */
    @Resource
    private AccountIdentityFacade identities;

    /** 返回本人的三个平台，包含尚未绑定的平台。 */
    @PostMapping("/list")
    @Operation(summary = "查询第三方账号绑定状态", description = "固定按 GOOGLE、FACEBOOK、APPLE 顺序返回。")
    public ApiResponse<List<IdentityVO>> list(@Valid @RequestBody IdentityListDTO request) {
        return ApiResponse.ok(identities.list(), RequestIds.current());
    }

    /** 只绑定未占用的第三方身份，重复绑定同一身份成功。 */
    @PostMapping("/bind")
    @Operation(summary = "绑定第三方账号", description = "40101 授权无效，40907 本平台已绑定其他身份，40908 该身份已被其他用户绑定。")
    public ApiResponse<Void> bind(@Valid @RequestBody IdentityBindDTO request) {
        identities.bind(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /** 当前会话保持有效，最后一种登录方式禁止解除。 */
    @PostMapping("/unbind")
    @Operation(summary = "解绑第三方账号", description = "已解绑可重复提交，40909 至少保留一个登录方式。")
    public ApiResponse<Void> unbind(@Valid @RequestBody IdentityUnbindDTO request) {
        identities.unbind(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
