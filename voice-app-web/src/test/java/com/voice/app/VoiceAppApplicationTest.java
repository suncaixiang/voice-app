package com.voice.app;

import com.voice.user.manager.BizOutboxRetryScheduler;
import com.voice.user.manager.MediaReviewRetryScheduler;
import com.voice.user.service.MediaReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Component;

import java.util.Arrays;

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
        assertNotNull(MediaReviewRetryScheduler.class.getMethod("start")
                .getAnnotation(org.springframework.context.event.EventListener.class));
        var componentsList = Arrays.asList(imports.value());
        for (Class<?> task : java.util.List.of(com.voice.user.manager.UserRelationRecalcScheduler.class,
                com.voice.user.im.ImRegisterScheduler.class, com.voice.user.manager.CountryDatabaseUpdater.class)) {
            assertTrue(componentsList.contains(task));
            assertFalse(org.springframework.core.annotation.AnnotatedElementUtils.hasAnnotation(
                    task, org.springframework.stereotype.Component.class));
        }
        try (var context = new AnnotationConfigApplicationContext()) {
            MediaReviewService reviews = mock(MediaReviewService.class);
            context.registerBean(MediaReviewService.class, () -> reviews);
            context.register(MediaReviewRetryScheduler.class);
            // 与正式入口一样启用 Spring 的计时器装配，只捕获投递，不启动真实业务任务。
            context.register(org.springframework.scheduling.annotation.SchedulingConfiguration.class,
                    org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration.class);
            var jobs = mock(com.voice.user.manager.FixedDelayJobs.class);
            context.registerBean(com.voice.user.manager.FixedDelayJobs.class, () -> jobs);
            context.refresh();
            assertNotNull(context.getBean(org.springframework.scheduling.TaskScheduler.class));
            context.getBean(MediaReviewRetryScheduler.class).start();
            var job = org.mockito.ArgumentCaptor.forClass(Runnable.class);
            verify(jobs).repeat(org.mockito.ArgumentMatchers.eq("media-review"),
                    org.mockito.ArgumentMatchers.eq(java.time.Duration.ofSeconds(15)), job.capture());
            job.getValue().run();
            verify(reviews).retryDue();
        }
    }

    @Test
    void schedulingIsEnabled() {
        assertNotNull(VoiceAppApplication.class.getAnnotation(EnableScheduling.class));
    }
}
