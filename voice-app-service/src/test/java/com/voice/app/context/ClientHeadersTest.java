package com.voice.app.context;

import com.voice.common.error.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 校验客户端公共请求头的必填规则和设备信息长度。
 *
 * @author scx
 */
class ClientHeadersTest {
    @Test
    void readsTheClientHeaders() {
        MockHttpServletRequest request = request();
        ClientHeaders.Value value = ClientHeaders.read(request);
        assertEquals("ios-idfv-001", value.deviceId());
        assertEquals("1.0.0", value.appVersion());
        assertEquals("IOS", value.platform());
        assertEquals("ar", value.language());
        assertEquals("iPhone 15 Pro", value.deviceModel());
        assertEquals("18.2.1", value.osVersion());
    }

    /** 两项设备信息独立选填，缺失或空白不影响另一项。 */
    @Test
    void acceptsPartialDeviceInformation() {
        var request = request();
        request.removeHeader(ClientHeaders.DEVICE_MODEL);
        var versionOnly = ClientHeaders.read(request);
        assertNull(versionOnly.deviceModel());
        assertEquals("18.2.1", versionOnly.osVersion());

        request.removeHeader(ClientHeaders.OS_VERSION);
        request.addHeader(ClientHeaders.OS_VERSION, "   ");
        request.addHeader(ClientHeaders.DEVICE_MODEL, " iPhone 15 Pro ");
        var modelOnly = ClientHeaders.read(request);
        assertEquals("iPhone 15 Pro", modelOnly.deviceModel());
        assertNull(modelOnly.osVersion());
    }

    /** 只在上报时检查长度，允许达到列宽上限。 */
    @ParameterizedTest
    @CsvSource({"X-Device-Model,128", "X-OS-Version,32"})
    void checksDeviceInformationLength(String name, int limit) {
        var request = request();
        request.removeHeader(name);
        request.addHeader(name, "a".repeat(limit + 1));
        assertThrows(BizException.class, () -> ClientHeaders.read(request));
        request.removeHeader(name);
        request.addHeader(name, "a".repeat(limit));
        var client = ClientHeaders.read(request);
        assertEquals("a".repeat(limit), name.equals(ClientHeaders.DEVICE_MODEL) ? client.deviceModel() : client.osVersion());
    }

    @Test
    void rejectsAMissingDevice() {
        MockHttpServletRequest request = request();
        request.removeHeader(ClientHeaders.DEVICE_ID);
        assertThrows(BizException.class, () -> ClientHeaders.read(request));
    }

    @Test
    void rejectsAnUnknownPlatform() {
        MockHttpServletRequest request = request();
        request.removeHeader(ClientHeaders.PLATFORM);
        request.addHeader(ClientHeaders.PLATFORM, "WEB");
        assertThrows(BizException.class, () -> ClientHeaders.read(request));
    }

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(ClientHeaders.DEVICE_ID, "ios-idfv-001");
        request.addHeader(ClientHeaders.APP_VERSION, "1.0.0");
        request.addHeader(ClientHeaders.PLATFORM, "ios");
        request.addHeader(ClientHeaders.LANGUAGE, "ar");
        request.addHeader(ClientHeaders.DEVICE_MODEL, " iPhone 15 Pro ");
        request.addHeader(ClientHeaders.OS_VERSION, " 18.2.1 ");
        return request;
    }
}
