package com.yantuji.diagnose;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * BR-01 业务日期口径：所有学习行为按 study_date 归集，默认凌晨 04:00 日切。
 * 本机实现为纯函数；真实工程中由统一工具类调用，禁止业务代码自行取当天日期。
 */
public final class BusinessDate {

    public static final int DEFAULT_CUTOVER_HOUR = 4;

    private BusinessDate() {
    }

    public static LocalDate of(LocalDateTime moment, int cutoverHour) {
        if (cutoverHour < 0 || cutoverHour > 23) {
            throw new IllegalArgumentException("日切小时必须在 0-23 之间: " + cutoverHour);
        }
        LocalDate date = moment.toLocalDate();
        return moment.getHour() < cutoverHour ? date.minusDays(1) : date;
    }

    public static LocalDate of(LocalDateTime moment) {
        return of(moment, DEFAULT_CUTOVER_HOUR);
    }
}
