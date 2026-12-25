package com.voice.app.module.auth.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.auth.assembler.AuthAssembler;
import com.voice.app.module.auth.model.request.IdentityBindDTO;
import com.voice.app.module.auth.model.request.IdentityUnbindDTO;
import com.voice.app.module.auth.model.response.IdentityVO;
import com.voice.user.enums.LoginMethod;
import com.voice.user.service.AccountIdentityService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 从认证上下文取得操作人与会话，处理本人第三方身份管理请求。
 *
 * @author scx
 */
@Service
public class AccountIdentityFacade {
    /** 管理绑定，不触发登录、注册或换发凭证。 */
    @Resource
    private AccountIdentityService identities;

    /** 只查询当前登录用户，不接受指定用户号。 */
    public List<IdentityVO> list() {
        return identities.list(LoginContext.requireUserId()).stream().map(AuthAssembler::identity).toList();
    }

    /** 第三方账号归属由 Core 根据授权凭证确认。 */
    public void bind(IdentityBindDTO request) {
        var login = LoginContext.requireSession();
        identities.bind(login.getAccount().getUserId(), login.getSessionId(),
                LoginMethod.parse(request.method()), request.identityToken());
    }

    /** 使用原始认证会话，不能由请求体替换操作人。 */
    public void unbind(IdentityUnbindDTO request) {
        var login = LoginContext.requireSession();
        identities.unbind(login.getAccount().getUserId(), login.getSessionId(), LoginMethod.parse(request.method()));
    }
}
