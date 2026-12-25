package com.voice.app.module.config.controller;

import com.voice.app.module.config.facade.SensitiveWordFacade;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 客户端全量同步敏感词，游客和正式账号登录后均可访问。
 *
 * @author scx
 */
@Tag(name = "敏感词")
@RestController
@RequestMapping("/sensitive-words")
public class SensitiveWordController {
    /** 词库查询入口。 */
    @Resource
    private SensitiveWordFacade facade;

    /** 不分页，成功返回空数组时客户端清空本地词库。 */
    @Operation(summary = "获取全部敏感词", description = "登录即可查询，无请求体。成功后全量覆盖本地词库，失败保留旧词库。")
    @PostMapping("/list")
    public ApiResponse<List<String>> list() {
        return ApiResponse.ok(facade.list(), RequestIds.current());
    }
}
