package com.voice.app;

import com.voice.user.manager.BizOutboxRetryScheduler;
import com.voice.user.manager.MediaReviewRetryScheduler;
import com.voice.user.service.MediaReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 客户端入口打开定时任务。
 *
 * @author scx
 */
class VoiceAppApplicationTest {
    /** App 扫描共享 Core 时，自动扫描和入口导入都不能启动出站任务。 */
    @Test
    void doesNotStartOutboxRetry() {
        var imports = VoiceAppApplication.class.getAnnotation(Import.class);
        assertFalse(Arrays.asList(imports.value()).contains(BizOutboxRetryScheduler.class));
        // 同时防止通过 @Service 等组合注解重新进入组件扫描。
        assertFalse(AnnotatedElementUtils.hasAnnotation(BizOutboxRetryScheduler.class, Component.class));
    }

    /** 只允许 App 显式开启机审扫描，其他扫描 Core 的服务不应自动启动它。 */
    @Test
    void importsReviewRetryOnlyAtAppEntry() throws NoSuchMethodException {
        var imports = VoiceAppApplication.class.getAnnotation(Import.class);
        assertTrue(Arrays.asList(imports.value()).contains(MediaReviewRetryScheduler.class));
        assertFalse(AnnotatedElementUtils.hasAnnotation(MediaReviewRetryScheduler.class, Component.class));
        var scheduled = MediaReviewRetryScheduler.class.getMethod("retry").getAnnotation(Scheduled.class);
        assertEquals("PT15S", scheduled.fixedDelayString());
        // 使用入口实际导入的类验证依赖注入，不启动真实调度线程。
        try (var context = new AnnotationConfigApplicationContext()) {
            MediaReviewService reviews = mock(MediaReviewService.class);
            context.registerBean(MediaReviewService.class, () -> reviews);
            context.register(MediaReviewRetryScheduler.class);
            context.refresh();
            context.getBean(MediaReviewRetryScheduler.class).retry();
            verify(reviews).retryDue();
        }
    }

    @Test
    void schedulingIsEnabled() {
        assertNotNull(VoiceAppApplication.class.getAnnotation(EnableScheduling.class));
    }
}
