package com.voice.app.module.config.controller;

import com.voice.app.module.config.facade.BannerFacade;
import com.voice.app.module.config.model.response.BannerVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Banner。不需要登录。只返回当前生效的记录。
 *
 * @author scx
 */
@Tag(name = "Banner")
@RestController
@RequestMapping("/banners")
public class BannerController {
    /** 客户端 Banner。 */
    @Resource
    private BannerFacade banners;

    /**
     * 按位置查询当前生效的 Banner。
     */
    @Operation(summary = "Banner 列表", description = "不需要登录。所有房间共用 ROOM 展示位。只返回已启用且到了展示时间的 Banner，按排序从小到大。"
            + "先看 jumpType，INTERNAL 再按 pageCode 进入房间或个人主页，EMBEDDED_H5 用 App 内 WebView，EXTERNAL 用系统浏览器。")
    @GetMapping
    public ApiResponse<List<BannerVO>> list(
            @Parameter(description = "HOME 首页，DISCOVER 发现页，ROOM 房间页", example = "HOME",
                    schema = @Schema(allowableValues = {"HOME", "DISCOVER", "ROOM"}))
            @RequestParam(required = false) String placement) {
        return ApiResponse.ok(banners.list(placement), RequestIds.current());
    }
}
