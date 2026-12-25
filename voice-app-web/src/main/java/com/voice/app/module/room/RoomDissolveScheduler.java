package com.voice.app.module.room;

import com.voice.room.service.RoomDissolveService;
import com.voice.user.manager.FixedDelayJobs;
import jakarta.annotation.Resource;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 只在 App 节点处理已满 48 小时的解散申请。
 *
 * @author scx
 */
@Component
public class RoomDissolveScheduler {
    /** 避免同一应用上下文重复注册。 */
    private final AtomicBoolean started = new AtomicBoolean();
    /** 复用短任务调度，上一轮完成后再等下一轮。 */
    @Resource
    private FixedDelayJobs jobs;
    /** 到期审核和正式解散。 */
    @Resource
    private RoomDissolveService dissolutions;

    /** 启动时立即处理积压申请，之后间隔十秒扫描。 */
    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (started.compareAndSet(false, true)) {
            jobs.repeat("room-dissolve", Duration.ofSeconds(10), dissolutions::processExpired);
        }
    }
}
