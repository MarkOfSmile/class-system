package com.zmy.classbuddy.config;

import com.zmy.classbuddy.service.WeeklyReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 周三初稿 / 周五定稿提醒。
 * 默认关闭，需显式开启 class-buddy.report-scheduler.enabled=true（生产开启，测试关闭）。
 */
@Component
@ConditionalOnProperty(name = "class-buddy.report-scheduler.enabled", havingValue = "true")
public class WeeklyReportScheduler {

    private static final Logger log = LoggerFactory.getLogger(WeeklyReportScheduler.class);

    private final WeeklyReportService reportService;

    public WeeklyReportScheduler(WeeklyReportService reportService) {
        this.reportService = reportService;
    }

    /** 周三 09:00 生成当周初稿：周一至周三数据。 */
    @Scheduled(cron = "0 0 9 * * WED", zone = "Asia/Shanghai")
    public void generateDraft() {
        try {
            int count = reportService.generateForAllClasses(LocalDate.now(), "五上同步 · 本周听读背汇总", false);
            log.info("周三周报初稿生成完成，班级数：{}", count);
        } catch (Exception e) {
            log.error("周三周报初稿生成失败", e);
        }
    }

    /** 周五 18:00 刷新当周初稿数据（周一至周五），不覆盖老师手工改判。 */
    @Scheduled(cron = "0 0 18 * * FRI", zone = "Asia/Shanghai")
    public void refreshDraft() {
        try {
            int count = reportService.generateForAllClasses(LocalDate.now(), null, true);
            log.info("周五周报数据刷新完成，班级数：{}", count);
        } catch (Exception e) {
            log.error("周五周报数据刷新失败", e);
        }
    }
}
