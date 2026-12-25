package com.voice.app.context;

import com.voice.common.error.BizException;
import com.voice.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 读取客户端固定请求头。
 *
 * @author scx
 */
public final class ClientHeaders {
    /** 客户端设备号。 */
    public static final String DEVICE_ID = "X-Device-Id";
    /** App 版本号。 */
    public static final String APP_VERSION = "X-App-Version";
    /** 客户端平台。 */
    public static final String PLATFORM = "X-Platform";
    /** 手机机型，由客户端上报。 */
    public static final String DEVICE_MODEL = "X-Device-Model";
    /** 手机系统版本。 */
    public static final String OS_VERSION = "X-OS-Version";
    /** 当前客户端语言。 */
    public static final String LANGUAGE = "Accept-Language";

    private ClientHeaders() {
    }

    /**
     * 校验设备号、App 版本、平台和语言，按需读取机型和系统版本。
     */
    public static Value read(HttpServletRequest request) {
        return new Value(
                deviceId(request.getHeader(DEVICE_ID)),
                appVersion(request.getHeader(APP_VERSION)),
                platform(request.getHeader(PLATFORM)),
                language(request.getHeader(LANGUAGE)),
                deviceInfo(request, DEVICE_MODEL, 128),
                deviceInfo(request, OS_VERSION, 32));
    }

    /** 机型和系统版本可分别省略，有值时按反馈表列宽限制长度。 */
    private static String deviceInfo(HttpServletRequest request, String header, int maxLength) {
        String value = request.getHeader(header);
        // 客户端取不到设备信息时可能传空白，反馈记录按未上报处理。
        if (value == null || value.isBlank()) {
            return null;
        }
        value = value.strip();
        if (value.length() > maxLength) {
            throw new BizException(ErrorCode.BAD_REQUEST, header + " 最多 " + maxLength + " 个字符");
        }
        return value;
    }

    private static String deviceId(String value) {
        String deviceId = required(value, "缺少 X-Device-Id");
        // 设备号会写入注册限制和登录记录，超长不能当成一台设备。
        if (deviceId.length() > 128) {
            throw new BizException(ErrorCode.BAD_REQUEST, "设备号不正确");
        }
        return deviceId;
    }

    private static String appVersion(String value) {
        String version = required(value, "缺少 X-App-Version");
        // 版本会写入登录记录，只收常见版本字符，并卡在 32 个字符以内。
        if (!version.matches("[0-9A-Za-z][0-9A-Za-z._-]{0,31}")) {
            throw new BizException(ErrorCode.BAD_REQUEST, "APP 版本不正确");
        }
        return version;
    }

    private static String platform(String value) {
        String platform = required(value, "缺少 X-Platform");
        String normalized = platform.toUpperCase();
        // 下游只存 IOS、ANDROID。大小写先收成同一档，其它值拒绝。
        if (!"IOS".equals(normalized) && !"ANDROID".equals(normalized)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "平台不正确");
        }
        return normalized;
    }

    private static String language(String value) {
        String language = required(value, "缺少 Accept-Language");
        // 只存语言标签。带权重的完整 Accept-Language 不能直接写入资料。
        if (!language.matches("[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*")) {
            throw new BizException(ErrorCode.BAD_REQUEST, "语言不正确");
        }
        return language;
    }

    private static String required(String value, String message) {
        // 缺头和纯空白都算没传。去掉首尾空白后，后面的长度和格式按内容判断。
        if (value == null || value.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
        return value.trim();
    }

    /**
     * 一次请求读出的客户端信息。
     *
     * @author scx
     */
    public record Value(
            /** 设备号。 */
            String deviceId,
            /** App 版本号。 */
            String appVersion,
            /** 客户端平台。 */
            String platform,
            /** 客户端语言。 */
            String language,
            /** 手机机型，未上报时为空。 */
            String deviceModel,
            /** 操作系统版本，未上报时为空。 */
            String osVersion) {
    }
}
