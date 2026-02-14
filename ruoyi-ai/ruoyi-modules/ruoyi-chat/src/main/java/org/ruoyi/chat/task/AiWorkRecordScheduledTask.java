package org.ruoyi.chat.task;

import cn.hutool.core.date.DateUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.service.ISysAiWorkService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "ruoyi.schedule", name = "aiwork-record-enabled", havingValue = "true")
public class AiWorkRecordScheduledTask {
    @Resource
    private ISysAiWorkService sysAiWorkService;

    /**
     * 每天 17:00 执行一次：将 create_time 超过 7 天的记录逻辑删除（del_flag = 2）
     */
    @Scheduled(cron = "0 0 17 * * ?")
    public void cronJob() {
        Date expireTime = DateUtil.offsetDay(new Date(), -7);
        int affected = sysAiWorkService.expireByCreateTime(expireTime);
        log.info("[AiWorkRecordScheduledTask] expireTime={}, affected={}", DateUtil.formatDateTime(expireTime), affected);
    }
}
