package com.voice.app.module.room;

import com.voice.room.service.RoomLifecycleService;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 撤权积压或提交失败不能阻止心跳清理，也不能卡住下一批。
 *
 * @author scx
 */
class RoomCleanupTest {
    /** 普通批次尚未完成时，强制退房任务也可直接调度。 */
    @Test
    void immediateRevocationDoesNotWaitForRegularBatch() {
        var service = mock(RoomLifecycleService.class);
        var cleanup = new RoomCleanup();
        List<Runnable> immediate = new ArrayList<>();
        var jobs = mock(com.voice.user.manager.FixedDelayJobs.class);
        TaskExecutor regular = mock(TaskExecutor.class);
        ReflectionTestUtils.setField(cleanup, "lifecycleService", service);
        ReflectionTestUtils.setField(cleanup, "jobs", jobs);
        ReflectionTestUtils.setField(cleanup, "worker", regular);
        ReflectionTestUtils.setField(cleanup, "immediate", (TaskExecutor) immediate::add);
        cleanup.start();
        var delay = java.time.Duration.ofSeconds(3);
        var captured = org.mockito.ArgumentCaptor.forClass(Runnable.class);
        verify(jobs).repeat(org.mockito.ArgumentMatchers.eq("room-expiry"),
                org.mockito.ArgumentMatchers.eq(delay), captured.capture());
        captured.getValue().run();
        verify(service).cleanup();
        verify(jobs).repeat(org.mockito.ArgumentMatchers.eq("room-close"),
                org.mockito.ArgumentMatchers.eq(delay), captured.capture());
        captured.getValue().run();
        verify(service).retryClosures();
        verify(jobs).repeat(org.mockito.ArgumentMatchers.eq("rtc"), org.mockito.ArgumentMatchers.eq(delay),
                org.mockito.ArgumentMatchers.same(regular), captured.capture());
        cleanup.revokeImmediately(new com.voice.room.model.RoomRevocationReady("target"));
        assertEquals(1, immediate.size());
        immediate.getFirst().run();
        verify(service).revokeNow("target");
        captured.getValue().run();
        verify(service).revokeExpired();
    }

    /** 并发数决定普通撤权调度链的条数，收到重复就绪事件不能叠加。 */
    @Test
    void startsOneLoopPerWorkerOnlyOnce() {
        var jobs = mock(com.voice.user.manager.FixedDelayJobs.class);
        var cleanup = new RoomCleanup();
        var worker = mock(TaskExecutor.class);
        ReflectionTestUtils.setField(cleanup, "jobs", jobs);
        ReflectionTestUtils.setField(cleanup, "worker", worker);
        ReflectionTestUtils.setField(cleanup, "concurrency", 4);
        ReflectionTestUtils.setField(cleanup, "lifecycleService", mock(RoomLifecycleService.class));
        cleanup.start();
        cleanup.start();
        verify(jobs, org.mockito.Mockito.times(4)).repeat(org.mockito.ArgumentMatchers.eq("rtc"),
                org.mockito.ArgumentMatchers.eq(java.time.Duration.ofSeconds(3)),
                org.mockito.ArgumentMatchers.same(worker), org.mockito.ArgumentMatchers.any(Runnable.class));
    }
}
