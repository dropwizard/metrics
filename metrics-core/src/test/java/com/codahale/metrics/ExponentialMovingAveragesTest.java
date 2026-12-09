package com.codahale.metrics;

import java.util.concurrent.TimeUnit;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ExponentialMovingAveragesTest
{
    @Test
    public void testMaxTicks()
    {
        final Clock clock = mock(Clock.class);
        when(clock.getTick()).thenReturn(0L, Long.MAX_VALUE);
        final ExponentialMovingAverages ema = new ExponentialMovingAverages(clock);
        ema.update(Long.MAX_VALUE);
        ema.tickIfNecessary();
        final long secondNanos = TimeUnit.SECONDS.toNanos(1);
        assertEquals(ema.getM1Rate(), Double.MIN_NORMAL * secondNanos, 0.0);
        assertEquals(ema.getM5Rate(), Double.MIN_NORMAL * secondNanos, 0.0);
        assertEquals(ema.getM15Rate(), Double.MIN_NORMAL * secondNanos, 0.0);
    }

    @Test
    public void testAllRatesSeeEachUpdate()
    {
        final long tick = TimeUnit.SECONDS.toNanos(5);
        final Clock clock = mock(Clock.class);
        when(clock.getTick()).thenReturn(0L, tick + 1, 3 * tick + 1);
        final ExponentialMovingAverages ema = new ExponentialMovingAverages(clock);
        final EWMA m1 = EWMA.oneMinuteEWMA();
        final EWMA m5 = EWMA.fiveMinuteEWMA();
        final EWMA m15 = EWMA.fifteenMinuteEWMA();

        ema.update(5);
        m1.update(5);
        m5.update(5);
        m15.update(5);
        ema.tickIfNecessary();
        m1.tick();
        m5.tick();
        m15.tick();
        assertEquals(1.0, ema.getM1Rate(), 0.0);
        assertEquals(1.0, ema.getM5Rate(), 0.0);
        assertEquals(1.0, ema.getM15Rate(), 0.0);

        // two ticks of catch-up, the first of which drains these updates
        ema.update(10);
        m1.update(10);
        m5.update(10);
        m15.update(10);
        ema.tickIfNecessary();
        for (int i = 0; i < 2; i++) {
            m1.tick();
            m5.tick();
            m15.tick();
        }
        assertEquals(m1.getRate(TimeUnit.SECONDS), ema.getM1Rate(), 0.0);
        assertEquals(m5.getRate(TimeUnit.SECONDS), ema.getM5Rate(), 0.0);
        assertEquals(m15.getRate(TimeUnit.SECONDS), ema.getM15Rate(), 0.0);
    }
}
