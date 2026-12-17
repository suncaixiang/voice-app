package com.voice.app.module.room;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证各环境的 IM 与 RTC 配置，签发听众凭证和离房撤权使用不同的密钥。
 *
 * @author scx
 */
class RoomRtcConfigTest {
    /** 直接读取打包的环境配置，不依赖工作目录或开发机的环境变量。 */
    private MockEnvironment environment(String profile) throws IOException {
        var env = new MockEnvironment();
        var resource = new ClassPathResource("voice-profile-" + profile + ".yml");
        new YamlPropertySourceLoader().load(profile, resource).forEach(env.getPropertySources()::addLast);
        return env;
    }

    /** 本地和测试环境仅靠各自的配置文件即可获得完整的项目和撤权参数。 */
    @ParameterizedTest
    @ValueSource(strings = {"local", "test"})
    void profileProvidesChatAndRtc(String profile) throws IOException {
        var env = environment(profile);
        String appId = env.getRequiredProperty("voice.agora.chat.app-id");
        String certificate = env.getRequiredProperty("voice.agora.chat.app-certificate");
        String secret = env.getRequiredProperty("voice.agora.rtc.customer-secret");
        // 仅断言格式和字段关系，失败时也不回显凭证。
        assertTrue(appId.matches("[0-9a-fA-F]{32}"));
        assertTrue(certificate.matches("[0-9a-fA-F]{32}"));
        assertFalse(env.getRequiredProperty("voice.agora.chat.rest-host").isBlank());
        assertTrue(appId.equals(env.getRequiredProperty("voice.agora.rtc.app-id")));
        assertTrue(certificate.equals(env.getRequiredProperty("voice.agora.rtc.app-certificate")));
        assertFalse(env.getRequiredProperty("voice.agora.rtc.customer-id").isBlank());
        assertFalse(secret.isBlank());
        assertFalse(certificate.equals(secret));
    }

    /** IM 更换签名配置后，房间无需再维护另一份项目编号和证书。 */
    @Test
    void rtcFollowsChatOverrides() throws IOException {
        var env = environment("test").withProperty("voice.agora.chat.app-id", "im-project")
                .withProperty("voice.agora.chat.app-certificate", "im-certificate");
        assertTrue("im-project".equals(env.getProperty("voice.agora.rtc.app-id")));
        assertTrue("im-certificate".equals(env.getProperty("voice.agora.rtc.app-certificate")));
    }

    /** 生产环境保留独立注入的项目和撤权凭证，不得回退到测试值。 */
    @Test
    void productionUsesItsOwnCredentials() throws IOException {
        var env = environment("prod").withProperty("AGORA_CHAT_APP_ID", "production-project")
                .withProperty("AGORA_CHAT_APP_CERTIFICATE", "production-certificate")
                .withProperty("AGORA_RTC_CUSTOMER_ID", "production-key")
                .withProperty("AGORA_RTC_CUSTOMER_SECRET", "production-secret");
        assertTrue("production-project".equals(env.getProperty("voice.agora.rtc.app-id")));
        assertTrue("production-certificate".equals(env.getProperty("voice.agora.rtc.app-certificate")));
        assertTrue("production-key".equals(env.getProperty("voice.agora.rtc.customer-id")));
        assertTrue("production-secret".equals(env.getProperty("voice.agora.rtc.customer-secret")));
        assertEquals(300, env.getRequiredProperty("voice.agora.rtc.ttl-seconds", Integer.class));
    }
}
