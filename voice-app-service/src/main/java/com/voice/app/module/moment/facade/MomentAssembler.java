package com.voice.app.module.moment.facade;

import com.voice.app.module.moment.model.response.MomentCommentVO;
import com.voice.app.module.moment.model.response.MomentImageVO;
import com.voice.app.module.moment.model.response.MomentLikeVO;
import com.voice.app.module.moment.model.response.MomentVO;
import com.voice.user.model.MomentCommentView;
import com.voice.user.model.MomentImageView;
import com.voice.user.model.MomentLikeView;
import com.voice.user.model.MomentView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 动态和评论展示字段白名单，公开地址由调用方提供。
 *
 * @author scx
 */
final class MomentAssembler {
    private MomentAssembler() {
    }

    /**
     * 对象键换成公开地址。删除人字段不回传。
     */
    static MomentVO view(MomentView item, Boolean online, boolean restricted, String avatarUrl, Function<String, String> url) {
        List<MomentImageVO> images = new ArrayList<>();
        // 没有图片列表时按无图，不给客户端塞 null。
        if (item.getImages() != null) {
            for (MomentImageView image : item.getImages()) {
                images.add(new MomentImageVO(image.getSort(), url.apply(image.getObjectKey()),
                        image.getStatus()));
            }
        }
        // 普通展示字段同名复制，图片泛型不同，必须替换为客户端模型并补上公开地址。
        MomentVO view = item.clone(MomentVO.class);
        view.setAvatarUrl(avatarUrl);
        view.setOnline(online);
        // Core 未填时按不能关注，避免客户端把 null 当成可以关注。
        view.setInteractionRestricted(restricted);
        view.setFollowable(!restricted && Boolean.TRUE.equals(item.getFollowable()));
        view.setImages(images);
        // 未登录或 Core 未填时按未赞展示，不把 null 交给客户端。
        view.setLiked(Boolean.TRUE.equals(item.getLiked()));
        // 审核状态只来自 Core 已确认的展示结果。
        view.setStatus(item.getStatus());
        return view;
    }

    /** 只返回点赞人展示资料和点赞时间，隐藏分页主键和头像对象键。 */
    static MomentLikeVO likeView(MomentLikeView item, String avatarUrl) {
        return new MomentLikeVO(item.userId(), item.nickname(), avatarUrl, item.likedAt());
    }

    /**
     * 评论给客户端看的字段。删除人不回传。
     */
    static MomentCommentVO commentView(MomentCommentView item, String avatarUrl, boolean restricted) {
        // 删除人可能是后台账号主键，和 8 位用户号混在一起会让客户端认错人。
        return new MomentCommentVO(item.getId(), item.getUserId(), item.getNickname(),
                avatarUrl, item.getContent(), item.getParentId(),
                item.getReplyToUserId(), item.getCreated(), restricted);
    }
}
