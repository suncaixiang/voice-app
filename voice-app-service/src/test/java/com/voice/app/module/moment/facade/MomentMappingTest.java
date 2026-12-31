package com.voice.app.module.moment.facade;

import com.voice.app.module.moment.model.request.CreateMomentCommentDTO;
import com.voice.app.module.moment.model.request.PublishMomentDTO;
import com.voice.user.model.MomentImageView;
import com.voice.user.model.MomentView;
import com.voice.user.model.command.CreateMomentCommentCommand;
import com.voice.user.model.command.PublishMomentCommand;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 验证动态和回复的业务字段复制，不从请求导入作者。
 *
 * @author scx
 */
class MomentMappingTest {
    /** 公开内容和历史点赞仍然展示，受限时不能关注或获取在线状态。 */
    @Test
    void preservesBlockedPublicPost() {
        var row = new MomentView();
        row.setContent("public");
        row.setFollowable(true);
        row.setLiked(true);
        row.setLikeCount(1);
        row.setCommentCount(2);
        var result = MomentAssembler.view(row, null, true, "avatar", key -> key);
        assertEquals("public", result.getContent());
        assertEquals(Boolean.TRUE, result.getLiked());
        assertEquals(1, result.getLikeCount());
        assertEquals(2, result.getCommentCount());
        assertEquals(Boolean.TRUE, result.getInteractionRestricted());
        assertEquals(Boolean.FALSE, result.getFollowable());
        assertNull(result.getOnline());
    }

    /** 浅复制后必须替换图片列表，缺省布尔值和展示地址以客户端约定为准。 */
    @Test
    void convertsImageTypesAndPresentationFields() {
        var row = new MomentView();
        row.setId(9L);
        row.setContent("hello");
        row.setCommentCount(3);
        row.setUserId("01234567");
        row.setAvatarKey("avatar");
        row.setDeletedById("internal");
        row.setStatus("COMPLETED");
        var image = new MomentImageView();
        image.setObjectKey("photo");
        image.setSort(2);
        row.setImages(List.of(image));
        var result = MomentAssembler.view(row, true, false, "cdn/preview", key -> "cdn/" + key);
        assertEquals(9L, result.getId());
        assertEquals("01234567", result.getUserId());
        assertEquals("hello", result.getContent());
        assertEquals(3, result.getCommentCount());
        assertEquals("COMPLETED", result.getStatus());
        assertEquals("cdn/preview", result.getAvatarUrl());
        assertEquals("avatar", row.getAvatarKey());
        assertEquals("cdn/photo", result.getImages().getFirst().url());
        assertEquals(2, result.getImages().getFirst().sort());
        assertEquals(Boolean.FALSE, result.getLiked());
        assertEquals(Boolean.FALSE, result.getFollowable());
        assertEquals(Boolean.TRUE, result.getOnline());
        assertEquals("photo", row.getImages().getFirst().getObjectKey());
        // 客户端动态不得透出后台删除人。
        assertThrows(NoSuchMethodException.class,
                () -> result.getClass().getMethod("getDeletedById"));
    }

    /** 图文发布保留图片顺序，回复保留父评论编号。 */
    @Test
    void copiesContentAndReplyTarget() {
        PublishMomentDTO post = new PublishMomentDTO();
        post.setObjectKeys(List.of("b", "a"));
        post.setContent("hello");
        PublishMomentCommand publish = post.clone(PublishMomentCommand.class);
        assertEquals("hello", publish.getContent());
        assertEquals(List.of("b", "a"), publish.getObjectKeys());
        assertNull(publish.getUserId());

        // 一级评论与回复通过可空的父评论编号区分。
        CreateMomentCommentDTO reply = new CreateMomentCommentDTO();
        reply.setContent("reply");
        assertNull(reply.clone(CreateMomentCommentCommand.class).getParentId());
        reply.setParentId(42L);
        CreateMomentCommentCommand comment = reply.clone(CreateMomentCommentCommand.class);
        assertEquals(42L, comment.getParentId());
        assertEquals("reply", comment.getContent());
        assertNull(comment.getUserId());
    }
}
