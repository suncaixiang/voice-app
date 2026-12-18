package com.voice.app.module.media.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.media.model.request.AnonymousMediaUploadDTO;
import com.voice.app.module.media.model.response.MediaObjectVO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.media.ImageScene;
import com.voice.infrastructure.media.model.MediaUpload;
import com.voice.infrastructure.media.model.StoredObject;
import com.voice.user.service.MediaResourceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 客户端媒体上传。对象键在 Core 按场景生成。
 *
 * @author scx
 */
@Service
public class MediaFacade {
    /** 共用的资源上传和登记服务。 */
    @Resource
    private MediaResourceService resources;

    /** 上传已登录用户的单个文件，不接收运营图或登录问题附件。 */
    public MediaObjectVO uploadImage(String scene, MultipartFile file) {
        ImageScene parsed = ImageScene.parse(scene);
        // 登录问题附件固定走独立入口，避免与其他反馈混用。
        if (parsed == ImageScene.ADMIN || parsed == ImageScene.LOGIN_FEEDBACK) {
            throw new BizException(ErrorCode.BAD_REQUEST, "图片场景不正确");
        }
        LoginContext.require();
        return upload(parsed, file);
    }

    /** 登录与注册问题附件支持免登录上传。 */
    public MediaObjectVO uploadAnonymous(AnonymousMediaUploadDTO request) {
        ImageScene scene = ImageScene.parse(request.scene());
        // 登录问题入口只允许独立的反馈场景，已登录用户也可使用。
        if (scene != ImageScene.LOGIN_FEEDBACK) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅支持上传登录与注册问题附件");
        }
        return upload(scene, request.file());
    }

    /** 两个入口共用文件上传和响应转换。 */
    private MediaObjectVO upload(ImageScene scene, MultipartFile file) {
        // 直接传递可重复读取的文件流，避免在内存中复制视频。
        var upload = new MediaUpload(scene, file, file == null ? 0L : file.getSize());
        StoredObject stored = resources.upload(upload);
        return new MediaObjectVO(stored.getObjectKey(), stored.getUrl());
    }
}
