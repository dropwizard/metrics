package com.codahale.metrics;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;

import static java.lang.Math.exp;

/**
 * An exponentially-weighted moving average.
 *
 * @see <a href="http://www.teamquest.com/pdfs/whitepaper/ldavg1.pdf">UNIX Load Average Part 1: How
 * It Works</a>
 * @see <a href="http://www.teamquest.com/pdfs/whitepaper/ldavg2.pdf">UNIX Load Average Part 2: Not
 * Your Average Average</a>
 * @see <a href="http://en.wikipedia.org/wiki/Moving_average#Exponential_moving_average">EMA</a>
 */
public class EWMA {
    private static final int INTERVAL = 5;
    private static final double SECONDS_PER_MINUTE = 60.0;
    private static final int ONE_MINUTE = 1;
    private static final int FIVE_MINUTES = 5;
    private static final int FIFTEEN_MINUTES = 15;
    private static final double M1_ALPHA = 1 - exp(-INTERVAL / SECONDS_PER_MINUTE / ONE_MINUTE);
    private static final double M5_ALPHA = 1 - exp(-INTERVAL / SECONDS_PER_MINUTE / FIVE_MINUTES);
    private static final double M15_ALPHA = 1 - exp(-INTERVAL / SECONDS_PER_MINUTE / FIFTEEN_MINUTES);

    private volatile boolean initialized = false;
    private volatile double rate = 0.0;

    private final LongAdder uncounted;
    private final double alpha, interval;

    /**
     * Creates a new EWMA which is equivalent to the UNIX one minute load average and which expects
     * to be ticked every 5 seconds.
     *
     * @return a one-minute EWMA
     */
    public static EWMA oneMinuteEWMA() {
        return oneMinuteEWMA(new LongAdder());
    }

    static EWMA oneMinuteEWMA(LongAdder uncounted) {
        return new EWMA(M1_ALPHA, INTERVAL, TimeUnit.SECONDS, uncounted);
    }

    /**
     * Creates a new EWMA which is equivalent to the UNIX five minute load average and which expects
     * to be ticked every 5 seconds.
     *
     * @return a five-minute EWMA
     */
    public static EWMA fiveMinuteEWMA() {
        return fiveMinuteEWMA(new LongAdder());
    }

    static EWMA fiveMinuteEWMA(LongAdder uncounted) {
        return new EWMA(M5_ALPHA, INTERVAL, TimeUnit.SECONDS, uncounted);
    }

    /**
     * Creates a new EWMA which is equivalent to the UNIX fifteen minute load average and which
     * expects to be ticked every 5 seconds.
     *
     * @return a fifteen-minute EWMA
     */
    public static EWMA fifteenMinuteEWMA() {
        return fifteenMinuteEWMA(new LongAdder());
    }

    static EWMA fifteenMinuteEWMA(LongAdder uncounted) {
        return new EWMA(M15_ALPHA, INTERVAL, TimeUnit.SECONDS, uncounted);
    }

    /**
     * Create a new EWMA with a specific smoothing constant.
     *
     * @param alpha        the smoothing constant
     * @param interval     the expected tick interval
     * @param intervalUnit the time unit of the tick interval
     */
    public EWMA(double alpha, long interval, TimeUnit intervalUnit) {
        this(alpha, interval, intervalUnit, new LongAdder());
    }

    /**
     * Create a new EWMA whose events are counted in the given counter, which may be shared with other EWMAs that
     * consume the same events. The counter's owner then updates and drains it, and ticks this EWMA with
     * {@link #tick(long)}.
     */
    private EWMA(double alpha, long interval, TimeUnit intervalUnit, LongAdder uncounted) {
        this.interval = intervalUnit.toNanos(interval);
        this.alpha = alpha;
        this.uncounted = uncounted;
    }

    /**
     * Update the moving average with a new value.
     *
     * @param n the new value
     */
    public void update(long n) {
        uncounted.add(n);
    }

    /**
     * Set the rate to the smallest possible positive value. Used to avoid calling tick a large number of times.
     */
    public void reset() {
        uncounted.reset();
        rate = Double.MIN_NORMAL;
    }

    /**
     * Mark the passage of time and decay the current rate accordingly.
     */
    public void tick() {
        tick(uncounted.sumThenReset());
    }

    /**
     * Mark the passage of time and decay the current rate accordingly, given the number of events since the last
     * tick. Used when the events are counted by the owner of a shared counter, as in
     * {@link ExponentialMovingAverages}.
     *
     * @param count the number of events since the last tick
     */
    void tick(long count) {
        final double instantRate = count / interval;
        if (initialized) {
            final double oldRate = this.rate;
            rate = oldRate + (alpha * (instantRate - oldRate));
        } else {
            rate = instantRate;
            initialized = true;
        }
    }

    /**
     * Returns the rate in the given units of time.
     *
     * @param rateUnit the unit of time
     * @return the rate
     */
    public double getRate(TimeUnit rateUnit) {
        return rate * (double) rateUnit.toNanos(1);
    }
}
