package com.voice.app.context;

/**
 * 当前请求的客户端信息。由请求头过滤器写入，请求结束时清掉。
 *
 * @author scx
 */
public final class ClientContext {
    private static final ThreadLocal<ClientHeaders.Value> CURRENT = new ThreadLocal<>();

    private ClientContext() {
    }

    public static void set(ClientHeaders.Value value) {
        CURRENT.set(value);
    }

    public static void clear() {
        CURRENT.remove();
    }

    /**
     * 当前请求的设备号。
     */
    public static String deviceId() {
        return require().deviceId();
    }

    /**
     * 当前请求的 APP 版本。
     */
    public static String appVersion() {
        return require().appVersion();
    }

    /**
     * 当前请求的平台，IOS 或 ANDROID。
     */
    public static String platform() {
        return require().platform();
    }

    /**
     * 当前请求的语言。
     */
    public static String language() {
        return require().language();
    }

    /** 当前请求上报的手机机型。 */
    public static String deviceModel() {
        return require().deviceModel();
    }

    /** 当前请求上报的操作系统版本。 */
    public static String osVersion() {
        return require().osVersion();
    }

    private static ClientHeaders.Value require() {
        ClientHeaders.Value value = CURRENT.get();
        // 过滤器没写入时按编程错误抛出。客户端缺头已经在过滤器里按参数错误拒绝。
        if (value == null) {
            throw new IllegalStateException("客户端请求头未读取");
        }
        return value;
    }
}
