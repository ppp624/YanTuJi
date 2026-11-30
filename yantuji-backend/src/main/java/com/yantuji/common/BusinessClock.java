package com.yantuji.common;

import com.yantuji.diagnose.BusinessDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class BusinessClock {

    private final int cutoverHour;

    public BusinessClock(@Value("${yantuji.cutover-hour:4}") int cutoverHour) {
        this.cutoverHour = cutoverHour;
    }

    public LocalDate today() {
        return of(LocalDateTime.now());
    }

    public LocalDate of(LocalDateTime moment) {
        return BusinessDate.of(moment, cutoverHour);
    }

    public int cutoverHour() {
        return cutoverHour;
    }
}
