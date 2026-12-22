package com.voice.app.module.test.facade;

import com.voice.app.context.LoginContext;
import com.voice.app.module.test.model.request.UpdateTokenExpireDTO;
import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import com.voice.infrastructure.config.RedisConfig;
import com.voice.infrastructure.config.VoiceProperties;
import com.voice.user.dataobject.UserAccountDO;
import com.voice.user.manager.LoginSessions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.redisson.api.RedissonClient;
import org.redisson.api.options.KeysScanOptions;
import org.springframework.boot.autoconfigure.data.redis.RedisProperties;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 使用真实签发、刷新和认证逻辑，验证测试入口与登录模块的 Redis 协议一致。
 *
 * @author scx
 */
@EnabledIfSystemProperty(named = "voice.test.redis.port", matches = "[0-9]+")
class TokenTestFacadeRedisTest {
    /** 保留目标用户号的前导零。 */
    private static final String USER = "01234567";
    /** 已授权的测试人员。 */
    private static final String OPERATOR = "87654321";
    /** 只连接显式指定的本机测试端口。 */
    private static RedissonClient redis;
    /** 每个用例独占前缀，避免清理其他测试的登录。 */
    private final String prefix = "auth:app:it:" + UUID.randomUUID() + ":";
    /** 用真实登录服务产生会话，避免测试自行假设 Redis 结构。 */
    private final LoginSessions sessions = new LoginSessions();
    /** 测试入口。 */
    private TokenTestFacade facade;

    /** 使用与业务相同的字符串编码。 */
    @BeforeAll
    static void connect() {
        var config = new RedisProperties();
        config.setHost("127.0.0.1");
        config.setPort(Integer.getInteger("voice.test.redis.port"));
        redis = new RedisConfig().redissonClient(config);
    }

    /** 释放测试连接池。 */
    @AfterAll
    static void disconnect() {
        redis.shutdown();
    }

    /** 让登录模块和测试入口共享同一个独立前缀。 */
    @BeforeEach
    void setUp() {
        var properties = new VoiceProperties();
        properties.getSecurity().getToken().setRedisKeyPrefix(prefix);
        ReflectionTestUtils.setField(sessions, "properties", properties);
        ReflectionTestUtils.setField(sessions, "redis", redis);
        sessions.init();
        facade = new TokenTestFacade(sessions, redis, OPERATOR);
        UserAccountDO operator = new UserAccountDO();
        operator.setUserId(OPERATOR);
        LoginContext.set(operator, "operator-session");
    }

    /** 只清理本用例写入的键和本线程登录身份。 */
    @AfterEach
    void clean() {
        LoginContext.clear();
        for (String key : redis.getKeys().getKeys(KeysScanOptions.defaults().pattern(prefix + "*"))) {
            redis.getKeys().delete(key);
        }
    }

    /** 真实轮换产生上一枚凭证，同时验证 Redis 物理过期和登录模块的自然过期错误码。 */
    @Test
    void shortenedTokensExpireTogether() {
        var first = sessions.issue(USER, null);
        var current = sessions.refresh(first.refreshToken());
        var other = sessions.issue(OPERATOR, null);
        String sessionKey = prefix + "session:" + current.sessionId();
        long start = System.currentTimeMillis();
        facade.update(new UpdateTokenExpireDTO(USER, 2));

        var state = redis.<String, String>getMap(sessionKey);
        long deadline = Long.parseLong(state.get("sessionExpiresAt"));
        assertTrue(deadline >= start + 2000 && deadline <= System.currentTimeMillis() + 2000);
        assertEquals(Long.toString(deadline), state.get("accessExpiresAt"));
        assertEquals(Long.toString(deadline), state.get("previousAccessExpiresAt"));
        var keys = List.of(prefix + "user:" + USER, sessionKey, prefix + "refresh:" + LoginSessions.hash(current.refreshToken()),
                accessKey(current), accessKey(first));
        for (String key : keys) {
            long ttl = redis.getKeys().remainTimeToLive(key);
            assertTrue(ttl > 0 && ttl <= 2000);
        }
        assertEquals(USER, sessions.authenticate(current.accessToken(), false));
        assertEquals(USER, sessions.authenticate(first.accessToken(), false));
        await().atMost(Duration.ofSeconds(6)).until(() -> redis.getKeys().countExists(keys.toArray(String[]::new)) == 0);
        assertEquals(ErrorCode.ACCESS_TOKEN_INVALID_OR_EXPIRED, assertThrows(BizException.class,
                () -> sessions.authenticate(current.accessToken(), true)).errorCode());
        assertEquals(ErrorCode.REFRESH_TOKEN_INVALID_OR_EXPIRED, assertThrows(BizException.class,
                () -> sessions.refresh(current.refreshToken())).errorCode());
        assertEquals(OPERATOR, sessions.authenticate(other.accessToken(), false));
    }

    /** 保留更短的旧凭证宽限期，重复操作和刷新均不能延长已缩短的会话。 */
    @Test
    void preservesEarlierDeadlines() {
        var first = sessions.issue(USER, null);
        var current = sessions.refresh(first.refreshToken());
        var state = redis.<String, String>getMap(prefix + "session:" + current.sessionId());
        String grace = state.get("previousAccessExpiresAt");
        facade.update(new UpdateTokenExpireDTO(USER, 300));
        String deadline = state.get("sessionExpiresAt");
        assertEquals(grace, state.get("previousAccessExpiresAt"));
        assertTrue(redis.getKeys().remainTimeToLive(accessKey(first)) <= 120_000);
        facade.update(new UpdateTokenExpireDTO(USER, 600));
        assertEquals(deadline, state.get("sessionExpiresAt"));
        assertEquals(Long.parseLong(deadline), sessions.refresh(current.refreshToken()).sessionExpiresAt());
    }

    /** 已过期的访问凭证不复活，没有登录的用户也不会被补建会话。 */
    @Test
    void missingMappingsAreNotRecreated() {
        var request = new UpdateTokenExpireDTO(USER, 30);
        assertEquals(ErrorCode.NOT_FOUND, assertThrows(BizException.class, () -> facade.update(request)).errorCode());
        var issued = sessions.issue(USER, null);
        redis.getKeys().delete(accessKey(issued));
        facade.update(request);
        assertFalse(redis.getBucket(accessKey(issued)).isExists());
        assertTrue(sessions.refresh(issued.refreshToken()).refreshExpiresIn() <= 30);
    }

    /** 本人被顶号后，先前设备的迟到请求不能调整新会话。 */
    @Test
    void replacedLoginCannotModifyNewDevice() {
        var current = sessions.issue(OPERATOR, null);
        var request = new UpdateTokenExpireDTO(OPERATOR, 10);
        assertEquals(ErrorCode.CONFLICT, assertThrows(BizException.class, () -> facade.update(request)).errorCode());
        assertTrue(redis.getKeys().remainTimeToLive(accessKey(current)) > 10_000);
    }

    /** 沿用签发服务的摘要算法定位测试凭证。 */
    private String accessKey(LoginSessions.Issued issued) {
        return prefix + "access:" + LoginSessions.hash(issued.accessToken());
    }
}
