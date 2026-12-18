package com.voice.app.module.config.controller;

import com.voice.app.module.config.facade.CountryFacade;
import com.voice.app.module.config.model.response.CountryVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 国家配置。不需要登录。只返回启用的国家。
 *
 * @author scx
 */
@Tag(name = "国家配置")
@RestController
@RequestMapping("/countries")
public class CountryController {
    @Resource
    private CountryFacade countries;

    /**
     * 查询全部启用的国家。
     */
    @Operation(summary = "国家列表", description = "不需要登录。只返回启用的国家，按排序从小到大。")
    @GetMapping
    public ApiResponse<List<CountryVO>> list() {
        return ApiResponse.ok(countries.list(), RequestIds.current());
    }
}
