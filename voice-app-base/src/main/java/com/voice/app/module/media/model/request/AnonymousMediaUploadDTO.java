package com.voice.app.module.media.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

/**
 * 登录与注册问题的单文件上传参数，不接收账号信息。
 *
 * @author scx
 */
public record AnonymousMediaUploadDTO(
        /** 免登录接口仅支持登录与注册问题附件。 */
        @NotBlank @Schema(description = "上传场景", allowableValues = "LOGIN_FEEDBACK") String scene,
        /** 单个文件的原始内容，文件类型和大小由媒体服务校验。 */
        @NotNull @Schema(type = "string", format = "binary") MultipartFile file
) {
}
