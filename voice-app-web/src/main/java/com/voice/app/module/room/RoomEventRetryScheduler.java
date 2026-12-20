package com.voice.app.module.room;

import org.springframework.stereotype.Component;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import com.voice.user.manager.FixedDelayJobs;
import java.time.Duration;
import jakarta.annotation.Resource;
import com.voice.room.service.RoomEventRetryService;

/**
 * 只在 App 节点调度房间事件补偿。
 *
 * @author scx
 */
@Component
public class RoomEventRetryScheduler {
    /** 补偿未送达的资料、管理员角色通知及原会话强制退房。 */
    @Resource
    private RoomEventRetryService events;

    /** 与提交后即时线程竞争同一条到期任务，未领取者不发送。 */
    @Resource
    private FixedDelayJobs jobs;
    /** 长批次工作使用单独执行器，不能拖住其他扫描。 */
    @Resource(name = "roomEventWorker")
    private org.springframework.core.task.TaskExecutor worker;


    /** 服务就绪后注册一次。 */
    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        jobs.repeat("room-events", Duration.ofSeconds(5), worker, this::retry);
    }

    /** 处理一轮到期任务。 */
    public void retry() {
        events.retry();
    }
}
