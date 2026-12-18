package com.voice.app.module.room;

import com.voice.room.service.RoomLifecycleService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 房间心跳超时清理。声网撤权交给应用线程池，避免慢请求阻塞调度。
 *
 * @author scx
 */
@Component
public class RoomCleanup {
    /** 后台撤权任务异常。 */
    private static final Logger LOG = LoggerFactory.getLogger(RoomCleanup.class);
    /** 上一批未结束时不重复排队。 */
    private final AtomicBoolean running = new AtomicBoolean();
    /** 由 Spring 管理执行器的启动和关闭。 */
    @Resource(name = "applicationTaskExecutor")
    private TaskExecutor worker;
    /** 成员会话清理。 */
    @Resource
    private RoomLifecycleService lifecycleService;

    /**
     * 每轮优先清理过期心跳。线程池繁忙时保留撤权任务等待下轮。
     */
    @Scheduled(fixedDelay = 3000)
    public void cleanup() {
        // 先清理过期在线成员，上一批声网撤权未结束也不影响本轮人数更新。
        lifecycleService.cleanup();
        // 上一批撤权还在跑就不再排队，避免堆积。
        if (!running.compareAndSet(false, true)) {
            return;
        }
        try {
            worker.execute(this::revoke);
        } catch (TaskRejectedException ex) {
            running.set(false);
            LOG.warn("声网撤权任务未能提交，下一轮重试", ex);
        }
    }

    /**
     * 失败的任务由 Redis 队列重试，无论成败均释放批次标记。
     */
    private void revoke() {
        try {
            lifecycleService.revokeExpired();
        } catch (RuntimeException ex) {
            LOG.warn("声网撤权队列处理失败", ex);
        } finally {
            running.set(false);
        }
    }
}
