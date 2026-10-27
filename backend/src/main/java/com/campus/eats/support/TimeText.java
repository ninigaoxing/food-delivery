package com.campus.eats.support;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 契约约定的时间格式 {@code yyyy-MM-dd HH:mm:ss}。 */
public final class TimeText {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeText() {
    }

    /** 当前时间。 */
    public static String now() {
        return LocalDateTime.now().format(FORMATTER);
    }

    /** 当前时间偏移若干分钟（正数为未来）。 */
    public static String offsetMinutes(long minutes) {
        return LocalDateTime.now().plusMinutes(minutes).format(FORMATTER);
    }
}
