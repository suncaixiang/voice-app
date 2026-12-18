package com.voice.app.module.im.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.im.model.response.ImChatPermissionVO;
import com.voice.app.module.im.model.response.ImCredentialVO;
import com.voice.app.module.im.model.response.ImProfileVO;
import com.voice.infrastructure.media.MediaStorageService;
import com.voice.user.im.model.ImCredential;
import com.voice.user.im.model.ImProfileView;
import com.voice.user.im.service.ImAccountService;
import com.voice.user.service.UserPresenceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 聊天凭证、资料和私聊权限。私信本身不经过这里。
 *
 * @author scx
 */
@Service
public class ImFacade {
    /** IM 账号和凭证。 */
    @Resource
    private ImAccountService imAccounts;
    /** 已公开头像拼地址。 */
    @Resource
    private MediaStorageService storage;
    /** 是否在线。 */
    @Resource
    private UserPresenceService presence;

    /**
     * 给当前登录账号签发 Chat User Token。不接受别人的 ID。
     */
    public ImCredentialVO credential() {
        ImCredential issued = imAccounts.credential(LoginContext.require());
        return new ImCredentialVO(issued.appId(), issued.imUserId(), issued.token(), issued.expireAt());
    }

    /**
     * 按 8 位展示号取聊天资料。注销的不要。不给对方现场注册 IM。
     *
     * @param userIds 8 位展示号
     */
    public List<ImProfileVO> profiles(List<String> userIds) {
        List<ImProfileView> views = imAccounts.profiles(userIds);
        // 本页在线一次查出，不在循环里逐个问 Presence。
        Map<String, Boolean> online = presence.batchIsOnline(views.stream().map(ImProfileView::userId).toList());
        List<ImProfileVO> result = new ArrayList<>(views.size());
        for (ImProfileView view : views) {
            result.add(profile(view, online));
        }
        return result;
    }

    /**
     * 头像键换成公开地址，并带上在线。
     */
    private ImProfileVO profile(ImProfileView view, Map<String, Boolean> online) {
        // 在线表没有这个人时按离线，避免把 null 交给客户端。
        return new ImProfileVO(view.userId(), view.imUserId(), view.nickname(),
                storage.publicUrl(view.avatarKey()), Boolean.TRUE.equals(online.get(view.userId())));
    }

    /**
     * 当前账号是否可以和对方开私聊。允许时 Core 会给双方注册 IM。资料走 profiles。
     *
     * @param targetUserId 对方 8 位展示号
     */
    public ImChatPermissionVO chatPermission(String targetUserId) {
        imAccounts.chatPermission(LoginContext.require(), targetUserId);
        return new ImChatPermissionVO(true);
    }

}
