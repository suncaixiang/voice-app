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
@Import(MediaReviewRetryScheduler.class)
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
}
