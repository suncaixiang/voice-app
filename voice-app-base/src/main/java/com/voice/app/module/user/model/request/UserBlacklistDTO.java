package com.voice.app.module.user.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 个人拉黑或解除目标，发起人一律取自登录上下文。
 *
 * @param userId 对方的八位用户号
 * @author scx
 */
public record UserBlacklistDTO(@NotBlank @Pattern(regexp = "[0-9]{8}") String userId) {
}
