package com.voice.app.module.auth.controller;

import com.voice.app.module.auth.facade.GuestUpgradeFacade;
import com.voice.app.module.auth.model.request.GuestUpgradeDTO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.config.VoiceProperties;
import com.voice.infrastructure.web.ClientAddresses;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前游客使用第三方授权原地转正。
 *
 * @author scx
 */
@Tag(name = "登录注册")
@RestController
@RequestMapping("/auth")
public class GuestUpgradeController {
    /** 当前游客转正入口。 */
    @Resource
    private GuestUpgradeFacade guests;
    /** 与正式注册共用客户端 IP 解析规则。 */
    @Resource
    private VoiceProperties properties;

    /** 无需房间参数，成功后继续使用原登录凭证。 */
    @Operation(summary = "游客转正", description = "先退出当前登录关联的房间，再将原账号转为待完善资料的正式账号。"
            + "保留用户号和登录凭证。40900 非游客，40908 平台身份已占用。")
    @PostMapping("/upgrade")
    public ApiResponse<Void> upgrade(@Valid @RequestBody GuestUpgradeDTO request, HttpServletRequest http) {
        guests.upgrade(request, ClientAddresses.clientIp(http, properties.getSecurity().isTrustForwarded()));
        return ApiResponse.ok(null, RequestIds.current());
    }
}
