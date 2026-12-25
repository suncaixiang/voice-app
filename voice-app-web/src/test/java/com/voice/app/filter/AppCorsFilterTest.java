package com.voice.app.filter;

import com.voice.app.config.WebProperties;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author scx
 */
class AppCorsFilterTest {
    private static final String PAGE = "http://127.0.0.1:8766";

    @Test
    void testPagePreflightStopsBeforeDeviceHeaders() throws ServletException, IOException {
        AppCorsFilter filter = filter(PAGE);
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/app/auth/login");
        request.addHeader("Origin", PAGE);
        request.addHeader("Access-Control-Request-Method", "POST");
        request.addHeader("Access-Control-Request-Headers", "content-type,x-device-id,x-app-version,x-platform,x-device-model,x-os-version,accept-language");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> continued.set(true));

        assertFalse(continued.get());
        assertEquals(204, response.getStatus());
        assertEquals(PAGE, response.getHeader("Access-Control-Allow-Origin"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").contains("X-Device-Id"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").contains("X-Device-Model"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").contains("X-OS-Version"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").contains("X-Room-Session-Id"));
    }

    @Test
    void testPagePostStillReachesTheApi() throws ServletException, IOException {
        AppCorsFilter filter = filter(PAGE);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/app/auth/login");
        request.addHeader("Origin", PAGE);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> continued.set(true));

        assertTrue(continued.get());
        assertEquals(PAGE, response.getHeader("Access-Control-Allow-Origin"));
    }

    @Test
    void emptyListAndOtherOriginsStayClosed() throws ServletException, IOException {
        assertPassesWithoutCors(filter(), PAGE);
        assertPassesWithoutCors(filter(PAGE), "http://127.0.0.1:8767");
        assertPassesWithoutCors(filter(PAGE), null);
    }

    private static AppCorsFilter filter(String... origins) {
        WebProperties web = new WebProperties();
        web.setCorsOrigins(List.of(origins));
        return new AppCorsFilter(web);
    }

    private static void assertPassesWithoutCors(AppCorsFilter filter, String origin) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/app/auth/login");
        if (origin != null) {
            request.addHeader("Origin", origin);
            request.addHeader("Access-Control-Request-Method", "POST");
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> continued.set(true));

        assertTrue(continued.get());
        assertNull(response.getHeader("Access-Control-Allow-Origin"));
    }
}
