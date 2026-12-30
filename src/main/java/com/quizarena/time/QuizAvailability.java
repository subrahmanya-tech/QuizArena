package com.quizarena.time;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

public final class QuizAvailability {
    public static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Kolkata");

    private QuizAvailability() {
    }

    public static Instant toInstant(LocalDateTime localDateTime) {
        return localDateTime.atZone(DISPLAY_ZONE).toInstant();
    }

    public static LocalDateTime toLocalDateTime(Instant instant) {
        return LocalDateTime.ofInstant(instant, DISPLAY_ZONE);
    }

    /** The opening instant is included; the closing instant is excluded. */
    public static boolean isAvailableAt(Instant startsAt, Instant endsAt, Instant now) {
        return !now.isBefore(startsAt) && now.isBefore(endsAt);
    }
}
