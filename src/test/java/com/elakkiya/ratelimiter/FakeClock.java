package com.elakkiya.ratelimiter;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

public class FakeClock implements LongSupplier {
    private final AtomicLong millis = new AtomicLong(0);
    public long getAsLong() { return millis.get(); }
    public void advance(long ms) { millis.addAndGet(ms); }
}
