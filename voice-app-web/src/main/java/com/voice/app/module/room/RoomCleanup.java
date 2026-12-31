package com.voice.app.module.room;

import org.springframework.context.event.EventListener;
import com.voice.room.model.RoomRevocationReady;
import com.voice.room.service.RoomLifecycleService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;

import org.springframework.stereotype.Component;


/**
 * 房间心跳超时清理。声网撤权交给应用线程池，避免慢请求阻塞调度。
 *
 * @author scx
 */
@Component
public class RoomCleanup {
    /** 后台撤权任务异常。 */
    private static final Logger LOG = LoggerFactory.getLogger(RoomCleanup.class);
    /** 避免相同应用上下文重复注册一组调度任务。 */
    private final java.util.concurrent.atomic.AtomicBoolean started = new java.util.concurrent.atomic.AtomicBoolean();
    /** 即时撤权和普通批次分别使用独立执行器。 */
    @Resource(name = "immediateRtcWorker")
    private TaskExecutor immediate;
    /** 普通撤权线程数与独立调度链一一对应，工作线程之间不等待。 */
    @org.springframework.beans.factory.annotation.Value("${voice.agora.rtc.revoke-concurrency:1}")
    private int concurrency = 1;
    /** 普通撤权批次与强制退房的即时任务独立调度。 */
    @Resource(name = "rtcWorker")
    private TaskExecutor worker;
    /** 只在一轮完成后登记下次触发。 */
    @Resource
    private com.voice.user.manager.FixedDelayJobs jobs;
    /** 成员会话清理。 */
    @Resource
    private RoomLifecycleService lifecycleService;

    /** 三项独立触发，任一清理失败不会跳过其他任务。 */
    @EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    public void start() {
        if (!started.compareAndSet(false, true)) {
            return;
        }
        var delay = java.time.Duration.ofSeconds(3);
        jobs.repeat("room-expiry", delay, lifecycleService::cleanup);
        jobs.repeat("room-close", delay, lifecycleService::retryClosures);
        for (int index = 0; index < concurrency; index++) {
            jobs.repeat("rtc", delay, worker, lifecycleService::revokeExpired);
        }
    }

    /** 踢出或拉黑时只领取刚释放的 RTC 编号，不等定时批次或历史积压。 */
    @EventListener
    public void revokeImmediately(RoomRevocationReady event) {
        try {
            immediate.execute(() -> {
                try {
                    lifecycleService.revokeNow(event.task());
                } catch (RuntimeException ex) {
                    LOG.warn("即时撤权失败，等待队列重试 type={}", ex.getClass().getSimpleName());
                }
            });
        } catch (TaskRejectedException ex) {
            LOG.warn("即时撤权线程繁忙，等待队列重试");
        }
    }
}
