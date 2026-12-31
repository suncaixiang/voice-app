package com.voice.app.module.moment.model.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 客户端看到的一条动态。
 *
 * @author scx
 */
@Schema(description = "动态")
public class MomentVO {
    /** 动态主键。 */
    @Schema(description = "动态主键")
    private Long id;
    /** 作者 8 位用户号。 */
    @Schema(description = "作者 8 位用户号")
    private String userId;
    /** 作者昵称。 */
    @Schema(description = "作者昵称")
    private String nickname;
    /** 作者头像地址。 */
    @Schema(description = "作者头像地址")
    private String avatarUrl;
    /** 作者当前是否在线。Redis 失败时本页接口返回 503，不会把人标成离线。 */
    @Schema(description = "作者当前是否在线")
    private Boolean online;
    /** 是否展示关注按钮。游客作者固定为 false，游客查看正式账号时点击可提示权限限制。 */
    @Schema(description = "是否展示关注按钮。游客作者固定为 false，游客查看正式账号时点击可提示权限限制")
    private Boolean followable;
    /** 双方任意方向拉黑。 */
    private Boolean interactionRestricted;

    /** 是否禁止新增互动。 */
    public Boolean getInteractionRestricted() {
        return interactionRestricted;
    }

    /** 设置双向限制。 */
    public void setInteractionRestricted(Boolean interactionRestricted) {
        this.interactionRestricted = interactionRestricted;
    }
    /** 正文。 */
    @Schema(description = "正文")
    private String content;
    /** 图片。 */
    @Schema(description = "图片")
    private List<MomentImageVO> images;
    /** 点赞数。 */
    @Schema(description = "点赞数")
    private Integer likeCount;
    /** 未删除的一级评论及所有回复的总数。 */
    @Schema(description = "未删除的一级评论及所有回复的总数")
    private Integer commentCount;
    /** 当前用户是否已赞。未登录为 false。 */
    @Schema(description = "当前用户是否已赞。未登录为 false")
    private Boolean liked;
    /** PENDING 待审核，COMPLETED 审核完成。 */
    @Schema(description = "PENDING待审核，COMPLETED审核完成", allowableValues = {"PENDING", "COMPLETED"})
    private String status;
    /** 发布时间。 */
    @Schema(description = "发布时间")
    private LocalDateTime created;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public Boolean getOnline() {
        return online;
    }

    public void setOnline(Boolean online) {
        this.online = online;
    }

    public Boolean getFollowable() {
        return followable;
    }

    public void setFollowable(Boolean followable) {
        this.followable = followable;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<MomentImageVO> getImages() {
        return images;
    }

    public void setImages(List<MomentImageVO> images) {
        this.images = images;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public Integer getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Integer commentCount) {
        this.commentCount = commentCount;
    }

    public Boolean getLiked() {
        return liked;
    }

    public void setLiked(Boolean liked) {
        this.liked = liked;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public void setCreated(LocalDateTime created) {
        this.created = created;
    }
}
