package com.voice.app.module.user.controller;

import com.voice.app.module.user.facade.RelationFacade;
import com.voice.app.module.user.model.request.RedDotReadDTO;
import com.voice.app.module.user.model.response.RedDotVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 个人中心红点。登录、重连、回前台拉列表。
 *
 * @author scx
 */
@Tag(name = "红点")
@RestController
@RequestMapping("/red-dot")
public class RedDotController {
    /** 红点。 */
    @Resource
    private RelationFacade relations;

    /**
     * 当前账号三类红点。
     */
    @Operation(summary = "红点列表", description = "需要登录。返回关注、粉丝、好友三类红点。版本字段是字符串。"
            + "登录、重连、回前台都应拉一次。")
    @GetMapping("/list")
    public ApiResponse<List<RedDotVO>> list() {
        return ApiResponse.ok(relations.redDots(), RequestIds.current());
    }

    /**
     * 已读一类红点。不能超过最新版本。
     */
    @Operation(summary = "红点已读", description = "需要登录。readVersion 用字符串。不能超过 latestVersion，也不能回退。"
            + "超过最新版本返回 40000。列表接口成功不会自动已读。")
    @PostMapping("/read")
    public ApiResponse<Void> read(@Valid @RequestBody RedDotReadDTO request) {
        relations.read(request);
        return ApiResponse.ok(null, RequestIds.current());
    }
}
