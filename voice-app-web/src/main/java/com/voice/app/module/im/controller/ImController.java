package com.voice.app.module.im.controller;

import com.voice.app.module.auth.RequireRegularAccount;
import com.voice.app.module.im.facade.ImFacade;
import com.voice.app.module.im.model.response.ImChatPermissionVO;
import com.voice.app.module.im.model.response.ImCredentialVO;
import com.voice.app.module.im.model.response.ImProfileVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 声网 Chat 凭证、聊天资料和私聊权限。普通私信不经过这里。
 *
 * @author scx
 */
@Tag(name = "即时通讯")
@RestController
@RequestMapping("/im")
public class ImController {
    /** 凭证、资料和私聊权限。 */
    @Resource
    private ImFacade im;

    /**
     * 给当前登录账号签发 Chat User Token。未注册时先兜底注册。
     */
    @RequireRegularAccount
    @Operation(summary = "Chat 凭证", description = "仅限正式账号，游客返回 40316。只签当前账号，不接受别人的 ID。"
            + "返回声网 App ID、username 和 User Token。续期打同一接口。"
            + "未配置声网或注册失败返回 50302。已封禁 40301。已注销 401。"
            + "不要把 Token 放进业务 Authorization。")
    @GetMapping("/credential")
    public ApiResponse<ImCredentialVO> credential(HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return ApiResponse.ok(im.credential(), RequestIds.current());
    }

    /**
     * 按 8 位展示号批量取聊天资料。上限 50。
     */
    @Operation(summary = "聊天资料", description = "需要登录。userIds 是 8 位展示号，最多 50 个，可逗号分隔。"
            + "返回 userId、imUserId、nickname、avatarUrl、online。注销账号不返回。"
            + "没有 IM 行时 imUserId 仍按规则算出，不给对方现场注册。"
            + "在线来自本系统 Presence，不是声网。")
    @GetMapping("/profiles")
    public ApiResponse<List<ImProfileVO>> profiles(
            @RequestParam(required = false) List<String> userIds) {
        return ApiResponse.ok(im.profiles(userIds), RequestIds.current());
    }

    /**
     * 当前账号是否可以和对方开私聊。资料走 profiles。创建会话仍走 SDK。
     */
    @RequireRegularAccount
    @Operation(summary = "私聊权限", description = "仅限正式账号，游客返回 40316。targetUserId 是对方 8 位展示号。"
            + "允许时保证双方已注册声网 IM，返回 allowed=true。资料和 imUserId 走 GET /im/profiles。"
            + "缺参数、非法号或和自己聊 400。对方不存在或已注销 404。"
            + "自己已封禁 40301。自己资料未完成 40310。对方是游客、已封禁或资料未完成 40306。"
            + "声网未配置或注册失败 50302，此时不要建会话。")
    @GetMapping("/chat-permission")
    public ApiResponse<ImChatPermissionVO> chatPermission(
            @RequestParam(required = false) String targetUserId) {
        return ApiResponse.ok(im.chatPermission(targetUserId), RequestIds.current());
    }
}
