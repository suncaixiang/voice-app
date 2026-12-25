package com.voice.app.module.user.assembler;

import com.voice.app.module.user.model.response.OnlineUserListVO;
import com.voice.app.module.user.model.response.OnlineUserVO;
import com.voice.common.api.PageResult;
import com.voice.user.model.OnlineUserView;

import java.util.function.Function;

/**
 * 在线用户名单展示转换。图片使用公开地址，关注按钮沿用服务端判断。
 *
 * @author scx
 */
public final class OnlineUserAssembler {
    private OnlineUserAssembler() {
    }

    /** 按 Core 返回的上线顺序组装当前页。 */
    public static OnlineUserListVO list(PageResult<OnlineUserView> page, Function<String, String> publicUrl,
                                        Function<OnlineUserView, String> avatarUrl) {
        // 只将已公开的头像和国旗对象键转换为地址，不能向客户端暴露存储键。
        var items = page.items().stream().map(row -> new OnlineUserVO(
                row.userId(), row.nickname(), avatarUrl.apply(row), row.gender(), row.age(),
                row.countryCode(), publicUrl.apply(row.countryFlagKey()), row.followable())).toList();
        return new OnlineUserListVO(items, page.nextCursor());
    }
}
