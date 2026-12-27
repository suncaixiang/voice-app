package com.voice.app.config;

import com.voice.app.context.ClientHeaders;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.method.HandlerMethod;

/**
 * 把客户端固定请求头写进接口文档。
 *
 * @author scx
 */
@Component
public class AppHeaderDoc implements OperationCustomizer {
    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {
        // 健康检查没有设备头，文档里不写这些必填项。
        if (handlerMethod.getBeanType().getPackageName().endsWith(".health")) {
            return operation;
        }
        header(operation, ClientHeaders.DEVICE_ID, true, "设备号，1 到 128 个字符", "ios-idfv-001");
        header(operation, ClientHeaders.APP_VERSION, true, "APP 版本", "1.0.0");
        header(operation, ClientHeaders.PLATFORM, true, "平台 IOS 或 ANDROID", "IOS");
        header(operation, ClientHeaders.DEVICE_MODEL, false, "手机机型，最多 128 个字符", "iPhone 15 Pro");
        header(operation, ClientHeaders.OS_VERSION, false, "操作系统版本，最多 32 个字符", "18.2.1");
        header(operation, ClientHeaders.LANGUAGE, true, "用户语言，例如 ar、en", "ar");
        header(operation, "X-Request-Id", false, "请求链路编号。不传则由服务端生成，并在响应头返回", "req-1");
        // 普通反馈提交和上传必须带凭证，登录问题上传、提交和类型查询均可选传。
        if (!mapped(handlerMethod, "/auth", "/login", "/refresh", "/guest/check")) {
            boolean optional = mapped(handlerMethod, "/feedback", "/issue-types", "/submit-anonymous")
                    || mapped(handlerMethod, "/media", "/images/upload-anonymous");
            String description = optional ? "可选，携带 Bearer {accessToken} 时校验并使用当前账号" : "访问凭证，格式 Bearer {accessToken}";
            header(operation, "Authorization", !optional, description, "Bearer abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQ");
        }
        return operation;
    }

    /** 按控制器与方法的完整映射匹配，避免放宽同模块的其他接口。 */
    private static boolean mapped(HandlerMethod handlerMethod, String prefix, String... paths) {
        RequestMapping type = handlerMethod.getBeanType().getAnnotation(RequestMapping.class);
        PostMapping method = handlerMethod.getMethodAnnotation(PostMapping.class);
        if (type == null || method == null || !contains(type.value(), prefix)) {
            return false;
        }
        for (String path : paths) {
            if (contains(method.value(), path)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String[] paths, String expected) {
        for (String path : paths) {
            // 路径要整段相等。前缀相同的接口不能被当成登录或刷新。
            if (expected.equals(path)) {
                return true;
            }
        }
        return false;
    }

    private static void header(Operation operation, String name, boolean required, String description, String example) {
        if (operation.getParameters() != null) {
            for (Parameter existing : operation.getParameters()) {
                // 方法上已经写过的同名头不再追加，避免文档出现两条。
                if (name.equalsIgnoreCase(existing.getName()) && "header".equals(existing.getIn())) {
                    return;
                }
            }
        }
        operation.addParametersItem(new Parameter()
                .name(name)
                .in("header")
                .required(required)
                .description(description)
                .example(example));
    }
}
