package com.voice.app.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 浏览器跨域来源。默认空，只有测试环境配置本机调试页。
 *
 * @author scx
 */
@Data
@Component
@ConfigurationProperties(prefix = "voice.web")
public class WebProperties {
    private List<String> corsOrigins = new ArrayList<>();
}
