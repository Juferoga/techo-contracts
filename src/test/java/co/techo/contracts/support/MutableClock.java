package co.techo.contracts.support;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public final class MutableClock extends Clock {

    private static final ZoneId ZONE = ZoneId.of("America/Bogota");

    private Instant instant;

    public MutableClock(LocalDate day) {
        moveTo(day);
    }

    public void moveTo(LocalDate day) {
        instant = day.atTime(12, 0).atZone(ZONE).toInstant();
    }

    @Override
    public ZoneId getZone() {
        return ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
