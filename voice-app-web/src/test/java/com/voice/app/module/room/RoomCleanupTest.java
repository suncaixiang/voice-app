package com.voice.app.module.room;

import com.voice.room.service.RoomLifecycleService;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * 撤权积压或提交失败不能阻止心跳清理，也不能卡住下一批。
 *
 * @author scx
 */
class RoomCleanupTest {
    @Test
    void rejectedBatchCanRetryAndPendingBatchDoesNotOverlap() {
        RoomLifecycleService members = mock(RoomLifecycleService.class);
        RoomCleanup cleanup = new RoomCleanup();
        ReflectionTestUtils.setField(cleanup, "lifecycleService", members);
        TaskExecutor rejecting = task -> {
            throw new TaskRejectedException("busy");
        };
        ReflectionTestUtils.setField(cleanup, "worker", rejecting);
        cleanup.cleanup();

        List<Runnable> pending = new ArrayList<>();
        TaskExecutor accepting = pending::add;
        ReflectionTestUtils.setField(cleanup, "worker", accepting);
        cleanup.cleanup();
        cleanup.cleanup();
        assertEquals(1, pending.size());
        pending.removeFirst().run();
        cleanup.cleanup();
        assertEquals(1, pending.size());
        verify(members, times(4)).cleanup();
        verify(members).revokeExpired();
    }
}
