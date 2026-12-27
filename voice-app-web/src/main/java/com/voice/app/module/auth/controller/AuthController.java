package com.voice.app.module.auth.controller;

import com.voice.app.module.auth.facade.AuthFacade;
import com.voice.app.module.auth.model.request.GuestLoginCheckDTO;
import com.voice.app.module.auth.model.request.LoginDTO;
import com.voice.app.module.auth.model.request.RefreshDTO;
import com.voice.app.module.auth.model.response.AccountVO;
import com.voice.app.module.auth.model.response.GuestLoginCheckVO;
import com.voice.app.module.auth.model.response.LoginVO;
import com.voice.app.module.auth.model.response.RefreshVO;
import com.voice.app.module.user.model.request.CompleteProfileDTO;
import com.voice.common.api.ApiResponse;
import com.voice.infrastructure.config.VoiceProperties;
import com.voice.infrastructure.web.ClientAddresses;
import com.voice.infrastructure.web.RequestIds;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录、退出、会话、完善资料和注销。
 *
 * @author scx
 */
@Tag(name = "登录注册")
@RestController
@RequestMapping("/auth")
public class AuthController {
    @Resource
    private AuthFacade auth;
    @Resource
    private VoiceProperties properties;

    /** 提供当前设备的三方登录记录标记，游客入口由客户端控制。 */
    @Operation(summary = "查询设备是否使用过第三方登录", description = "无需登录，传空对象。设备号取自 X-Device-Id，使用过三方登录或转正后返回 true。")
    @PostMapping("/guest/check")
    public ApiResponse<GuestLoginCheckVO> checkGuestLogin(@Valid @RequestBody GuestLoginCheckDTO request,
                                                         HttpServletResponse response) {
        // 三方登录或游客转正可能刚刚完成，不能复用登录页的旧结果。
        noStore(response);
        return ApiResponse.ok(auth.checkGuestLogin(), RequestIds.current());
    }

    /**
     * 四种登录。没有可登录的账号时，在这里完成注册。
     */
    @Operation(summary = "登录或注册", description = "四种登录：FACEBOOK、GOOGLE、APPLE、GUEST。"
            + "没有可登录的账号时在这里注册。平台号已绑在未注销账号上时，登录那个账号。"
            + "成功时同时返回 Access Token 和 Refresh Token。"
            + "错误码：40101 身份校验失败，40301 已封禁，40302 设备注册已满，40303 IP 注册已满，40901 请稍后重试。")
    @PostMapping("/login")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginDTO request, HttpServletRequest http, HttpServletResponse response) {
        noStore(response);
        return ApiResponse.ok(auth.login(request, ClientAddresses.clientIp(http, properties.getSecurity().isTrustForwarded())), RequestIds.current());
    }

    /**
     * 用 Refresh Token 换一对新凭证。不需要 Access Token，也不延长 30 天会话。
     */
    @Operation(summary = "刷新登录凭证", description = "提交 Refresh Token，返回新的 Access Token 和 Refresh Token。"
            + "旧 Access Token 在宽限期内仍可使用。旧 Refresh Token 立即不能再换另一对新凭证。"
            + "60 秒内用原 Refresh Token 重试可取回同一对凭证。若已再次刷新，返回 40906，保留最新凭证并停止重试旧凭证。"
            + "错误码：40104 刷新凭证无效或已过期，40105 登录已注销，40106 刷新凭证已使用，42900 请求过于频繁，50300 登录服务暂时不可用。")
    @PostMapping("/refresh")
    public ApiResponse<RefreshVO> refresh(@Valid @RequestBody RefreshDTO request, HttpServletResponse response) {
        noStore(response);
        return ApiResponse.ok(auth.refresh(request.refreshToken()), RequestIds.current());
    }

    /**
     * 启动时确认凭证是否有效，并返回当前账号。
     */
    @Operation(summary = "当前账号", description = "启动时确认凭证是否有效，返回当前账号和是否在线。"
            + "错误码：40102 未携带凭证，40103 访问凭证无效或已过期，40105 登录已注销，40301 已封禁，"
            + "50300 登录服务暂时不可用，50301 在线状态暂时不可用。")
    @GetMapping("/account")
    public ApiResponse<AccountVO> account() {
        return ApiResponse.ok(auth.account(), RequestIds.current());
    }

    /**
     * 普通用户补资料。未满 18 岁保持资料未完成，不占名额。
     */
    @Operation(summary = "完善资料", description = "只给资料未完成的普通用户使用。未满 18 岁仍是 INCOMPLETE，不占名额，可以改生日再提交。"
            + "头像和背景图传上传接口返回的对象键。资料会先保存。头像、背景图在这次提交里发生变化时才开始审核。"
            + "错误码：40302 设备注册已满，40303 IP 注册已满，40304 未满 18 岁。")
    @PostMapping("/profile")
    public ApiResponse<Void> complete(@Valid @RequestBody CompleteProfileDTO request) {
        auth.complete(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 修改资料。任何已登录账号都可以调用。状态不变。换图后所有人先看到默认图。
     */
    @Operation(summary = "更新资料", description = "任何已登录账号都可以调用。校验和完善资料相同，不修改账号状态，不重新占用注册名额。"
            + "头像和背景图有变化时进入审核。通过前使用默认图，机审通过即可展示，人工结论优先。"
            + "改了国家会同步该用户所有房间。成功返回空数据，最新资料通过 GET /app/auth/account 查询。错误码：40000 字段不正确，40304 未满 18 岁。")
    @PostMapping("/profile/update")
    public ApiResponse<Void> update(@Valid @RequestBody CompleteProfileDTO request) {
        auth.update(request);
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 退出当前登录。账号保留，当前凭证立即失效。
     */
    @Operation(summary = "退出登录", description = "需要 Access Token。当前凭证、宽限期内的旧 Access Token 和 Refresh Token 立即失效。"
            + "账号保留，可以再次登录。错误码：40102 未携带凭证，40103 访问凭证无效或已过期，40105 登录已注销。")
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        auth.logout();
        return ApiResponse.ok(null, RequestIds.current());
    }

    /**
     * 注销后登录身份删除，同一平台可以再注册一个新账号。
     */
    @Operation(summary = "注销", description = "注销后解散本人房间，解除管理员身份，清除本人房间关注和双向用户关注，重算好友关系。"
            + "删除第三方绑定，同一平台可重新注册。8 位用户 ID 不回收，当前凭证立即失效。")
    @PostMapping("/cancel")
    public ApiResponse<Void> cancel() {
        auth.cancel();
        return ApiResponse.ok(null, RequestIds.current());
    }

    private static void noStore(HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }
}
