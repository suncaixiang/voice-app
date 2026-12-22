package com.voice.app.module.test.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.test.model.request.UpdateTokenExpireDTO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.user.manager.LoginSessions;
import org.redisson.api.BatchOptions;
import org.redisson.api.RBatch;
import org.redisson.api.RedissonClient;
import org.redisson.client.RedisException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 本地及测试环境按用户号缩短 App 登录有效期，沿用登录模块的会话字段和键前缀。
 *
 * @author scx
 */
@Profile("(local | test) & !prod")
@Service
public class TokenTestFacade {
    /** 只记录操作人、目标用户和请求秒数。 */
    private static final Logger LOG = LoggerFactory.getLogger(TokenTestFacade.class);
    /** 只读取定位凭证和判断剩余有效期所需的字段。 */
    private static final Set<String> FIELDS = Set.of("userId", "currentRefreshTokenHash", "sessionExpiresAt",
            "currentAccessTokenHash", "accessExpiresAt", "previousAccessTokenHash", "previousAccessExpiresAt");

    /** 允许操作的测试人员用户号，未配置时无人有权调用。 */
    private final Set<String> operators;
    /** 复用当前 App 的登录键前缀。 */
    private final LoginSessions sessions;
    /** 与签发登录凭证共用字符串编码及 Redis 实例。 */
    private final RedissonClient redis;

    /** 测试人员配置按逗号拆分为字符串，保留用户号的前导零。 */
    public TokenTestFacade(LoginSessions sessions, RedissonClient redis, @Value("${voice.test.token.operators:}") String operators) {
        this.sessions = sessions;
        this.redis = redis;
        this.operators = StringUtils.commaDelimitedListToSet(operators);
    }

    /** 操作人由登录过滤器绑定，请求体中的用户号仅用于定位目标登录。 */
    public void update(UpdateTokenExpireDTO request) {
        LoginContext login = LoginContext.requireSession();
        String operator = login.getAccount().getUserId();
        if (!operators.contains(operator)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        try {
            shorten(request, login);
        } catch (RedisException | NumberFormatException ex) {
            // 连接异常或会话时间损坏时不把目标用户误报为已退出。
            throw new BizException(ErrorCode.AUTH_SERVICE_UNAVAILABLE, ErrorCode.AUTH_SERVICE_UNAVAILABLE.message(), ex);
        }
        LOG.info("测试调整登录有效期 operator={} userId={} expireSeconds={}", operator, request.userId(), request.expireSeconds());
    }

    /** 定位目标会话。操作自己的账号时，迟到的请求不能调整新设备的登录。 */
    private String requireSessionId(String userKey, String userId, LoginContext login) {
        String id = redis.<String>getBucket(userKey).get();
        if (id == null || id.isBlank()) {
            throw new BizException(ErrorCode.NOT_FOUND, "目标用户没有有效登录");
        }
        if (userId.equals(login.getAccount().getUserId()) && !id.equals(login.getSessionId())) {
            throw new BizException(ErrorCode.CONFLICT, "登录已变更，请重新确认");
        }
        return id;
    }

    /** 按登录模块的截止时间缩短会话及关联映射，保留原有登录和续期时间。 */
    private void shorten(UpdateTokenExpireDTO request, LoginContext login) {
        String prefix = sessions.redisPrefix();
        String userKey = prefix + "user:" + request.userId();
        String id = requireSessionId(userKey, request.userId(), login);
        String sessionKey = prefix + "session:" + id;
        Map<String, String> state = redis.<String, String>getMap(sessionKey).getAll(FIELDS);
        long now = System.currentTimeMillis();
        long sessionEnd = Long.parseLong(state.getOrDefault("sessionExpiresAt", "0"));
        if (!request.userId().equals(state.get("userId")) || sessionEnd <= now) {
            throw new BizException(ErrorCode.NOT_FOUND, "目标用户没有有效登录");
        }
        long deadline = now + TimeUnit.SECONDS.toMillis(request.expireSeconds());
        // 同一会话重复调整时只允许提前到期，不能重新延长登录。
        if (deadline >= sessionEnd) {
            return;
        }
        String refreshKey = prefix + "refresh:" + state.get("currentRefreshTokenHash");
        requireCurrent(userKey, refreshKey, id);

        // 同一批次写入绝对截止时间，避免多次相对计时导致凭证与会话先后失效。
        RBatch batch = redis.createBatch(BatchOptions.defaults().executionMode(BatchOptions.ExecutionMode.IN_MEMORY_ATOMIC));
        String current = shortenAccess(batch, prefix, state.get("currentAccessTokenHash"), state.get("accessExpiresAt"), deadline);
        String previous = shortenAccess(batch, prefix, state.get("previousAccessTokenHash"), state.get("previousAccessExpiresAt"), deadline);
        batch.<String, String>getMap(sessionKey).putAllAsync(Map.of("sessionExpiresAt", Long.toString(deadline),
                "accessExpiresAt", current, "previousAccessExpiresAt", previous));
        batch.getKeys().expireAtAsync(sessionKey, deadline);
        batch.getKeys().expireAtAsync(refreshKey, deadline);
        batch.getKeys().expireAtAsync(userKey, deadline);
        batch.execute();
    }

    /** 写入前复核用户索引和当前刷新凭证，发现已退出、顶号或轮换时放弃旧快照。 */
    private void requireCurrent(String userKey, String refreshKey, String id) {
        RBatch batch = redis.createBatch(BatchOptions.defaults().executionMode(BatchOptions.ExecutionMode.IN_MEMORY_ATOMIC));
        batch.getBucket(userKey).getAsync();
        batch.getBucket(refreshKey).getAsync();
        var mappings = batch.execute().getResponses();
        if (!id.equals(mappings.getFirst()) || !id.equals(mappings.getLast())) {
            throw new BizException(ErrorCode.CONFLICT, "登录凭证已变更，请重新确认");
        }
    }

    /** 当前访问凭证和宽限期旧凭证分别保留更早的截止时间，过期的映射不补建。 */
    private static String shortenAccess(RBatch batch, String prefix, String hash, String expiresAt, long deadline) {
        if (hash == null || hash.isBlank()) {
            return "0";
        }
        if (Long.parseLong(expiresAt) <= deadline) {
            return expiresAt;
        }
        batch.getKeys().expireAtAsync(prefix + "access:" + hash, deadline);
        return Long.toString(deadline);
    }
}
