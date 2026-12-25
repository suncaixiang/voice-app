package com.voice.app.module.room;

import com.voice.room.service.RoomDissolveService;
import com.voice.user.manager.FixedDelayJobs;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 验证 App 就绪事件只启动一次解散申请处理。
 *
 * @author scx
 */
class RoomDissolveSchedulerTest {
    /** 重复就绪事件不产生第二条扫描任务。 */
    @Test
    void startsOnceAndProcessesExpiredApplications() {
        var jobs = mock(FixedDelayJobs.class);
        var service = mock(RoomDissolveService.class);
        var scheduler = new RoomDissolveScheduler();
        ReflectionTestUtils.setField(scheduler, "jobs", jobs);
        ReflectionTestUtils.setField(scheduler, "dissolutions", service);
        scheduler.start();
        scheduler.start();
        var work = ArgumentCaptor.forClass(Runnable.class);
        verify(jobs).repeat(eq("room-dissolve"), eq(Duration.ofSeconds(10)), work.capture());
        work.getValue().run();
        verify(service).processExpired();
    }
}
