package com.college.attendance.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/** "Today" in the college's time zone (servers usually run in UTC). */
@Component
public class AppClock {
    @Value("${app.timezone:Asia/Kolkata}")
    private String timezone;

    public LocalDate today() {
        return LocalDate.now(ZoneId.of(timezone));
    }
}
