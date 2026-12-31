package com.voice.app.module.user.model.response;

/**
 * 个人黑名单中的公开资料。
 *
 * @param userId 用户号
 * @param nickname 昵称
 * @param avatarUrl 公开头像
 * @author scx
 */
public record UserBlacklistVO(String userId, String nickname, String avatarUrl) {
}
