package com.voice.app.module.test.controller;

import com.voice.app.module.test.facade.TokenTestFacade;
import com.voice.app.module.test.model.request.UpdateTokenExpireDTO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 供授权测试人员验证 App 登录凭证自然过期后的客户端行为。
 *
 * @author scx
 */
@Profile("(local | test) & !prod")
@Tag(name = "登录测试")
@RestController
public class TokenTestController {
    /** 校验测试权限并调整目标账号的当前登录。 */
    @Resource
    private TokenTestFacade tokens;

    /** 同步缩短访问凭证和刷新凭证的剩余有效期。 */
    @Operation(summary = "缩短 App 登录有效期", description = "仅限本地和测试环境的授权账号。已有凭证不会延长，已失效的凭证不会恢复。")
    @PostMapping("/test/token/update")
    public ApiResponse<Void> update(@Valid @RequestBody UpdateTokenExpireDTO request) {
        tokens.update(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
