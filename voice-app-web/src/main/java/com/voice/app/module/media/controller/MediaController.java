package com.voice.app.module.media.controller;

import com.voice.app.module.media.facade.MediaFacade;
import com.voice.app.module.media.model.request.AnonymousMediaUploadDTO;
import com.voice.app.module.media.model.response.MediaObjectVO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 客户端媒体上传。仅反馈场景允许未登录上传图片和视频。
 *
 * @author scx
 */
@Tag(name = "媒体")
@RestController
@RequestMapping("/media")
public class MediaController {
    /** 按上传场景登记媒体资源。 */
    @Resource
    private MediaFacade media;

    /**
     * 按场景上传单个文件，附件总数在提交对应业务时校验。
     */
    @Operation(summary = "上传媒体资源", description = "需要登录。AVATAR、BACKGROUND、MOMENT、ROOM_COVER 仅支持图片。"
            + "FEEDBACK、REPORT 还支持 MP4、MOV，举报证据免审。所有场景单文件最多 50 MiB，整请求最多 52 MiB，返回 objectKey 和 url。")
    @PostMapping("/images/upload")
    public ApiResponse<MediaObjectVO> uploadImage(@RequestParam("scene") String scene, @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(media.uploadImage(scene, file), RequestIds.current());
    }

    /** 免登录上传使用 multipart 表单绑定场景和单个文件。 */
    @Operation(summary = "上传登录与注册问题附件", description = "只接受 LOGIN_FEEDBACK 场景，用于 LOGIN_REGISTRATION。"
            + "图片或 MP4、MOV 单个最多 50 MiB，整请求最多 52 MiB。Authorization 可选。")
    @PostMapping(value = "/images/upload-anonymous", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<MediaObjectVO> uploadAnonymous(@Valid @ModelAttribute AnonymousMediaUploadDTO request) {
        return ApiResponse.ok(media.uploadAnonymous(request), RequestIds.current());
    }
}
