package com.voice.app;

import com.voice.user.manager.MediaReviewRetryScheduler;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 客户端服务入口。
 *
 * @author scx
 */
@EnableScheduling
@Import({MediaReviewRetryScheduler.class, com.voice.user.im.ImRegisterScheduler.class,
        com.voice.user.manager.UserRelationRecalcScheduler.class, com.voice.user.manager.CountryDatabaseUpdater.class,
        com.voice.user.manager.FixedDelayJobs.class})
@MapperScan(basePackages = "com.voice", annotationClass = Mapper.class)
@SpringBootApplication(scanBasePackages = "com.voice")
public class VoiceAppApplication {
    private static final Logger log = LoggerFactory.getLogger(VoiceAppApplication.class);

    /** App 仅连接业务库，房间提交回调和普通业务使用同一个事务管理器。 */
    @org.springframework.context.annotation.Bean(name = {"transactionManager", "userTransactionManager"})
    public org.springframework.jdbc.support.JdbcTransactionManager transactionManager(javax.sql.DataSource dataSource) {
        return new org.springframework.jdbc.support.JdbcTransactionManager(dataSource);
    }

    public static void main(String[] args) {
        SpringApplication.run(VoiceAppApplication.class, args);
        log.info("Server start success");
    }

    /** 关系批次持有分布式游标锁，不能与其他任务互相等待。 */
    @org.springframework.context.annotation.Bean
    public org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor relationWorker() {
        return com.voice.user.manager.BusinessWorkers.bounded("relation", 1, 1);
    }

    /** 国家库下载和解压独立于短周期任务。 */
    @org.springframework.context.annotation.Bean
    public org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor geoWorker() {
        return com.voice.user.manager.BusinessWorkers.bounded("geo", 1, 0);
    }

    /** 每个普通撤权工作线程独立拉取，额度未知时维持一个线程。 */
    @org.springframework.context.annotation.Bean
    public org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor rtcWorker(
            @org.springframework.beans.factory.annotation.Value("${voice.agora.rtc.revoke-concurrency:1}") int workers) {
        return com.voice.user.manager.BusinessWorkers.bounded("rtc", workers, 0);
    }

    /** 拉黑撤权不等待历史批次。 */
    @org.springframework.context.annotation.Bean
    public org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor immediateRtcWorker() {
        return com.voice.user.manager.BusinessWorkers.bounded("rtc-now", 1, 16);
    }
}
