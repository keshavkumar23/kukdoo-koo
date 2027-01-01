package com.kukdookoo;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** System clock that tests can pin to an instant. */
public class MutableClock extends Clock {

    private volatile Instant fixed;

    public void set(String instant) {
        fixed = Instant.parse(instant);
    }

    public void reset() {
        fixed = null;
    }

    @Override
    public Instant instant() {
        return fixed != null ? fixed : Instant.now();
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException();
    }
}
