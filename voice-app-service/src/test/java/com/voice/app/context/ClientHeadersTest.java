package com.voice.app.context;

import com.voice.common.error.BizException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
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
        return request;
    }
}
