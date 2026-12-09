package com.codahale.metrics.benchmarks;

import com.codahale.metrics.Clock;
import com.codahale.metrics.ExponentialMovingAverages;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
public class ExponentialMovingAveragesBenchmark {

    private static final long TICK_INTERVAL = TimeUnit.SECONDS.toNanos(5) + 1;

    private final ExponentialMovingAverages movingAverages = new ExponentialMovingAverages();

    // It's intentionally not declared as final to avoid constant folding
    private long nextValue = 1;

    @State(Scope.Thread)
    public static class Ticking {
        private final ManualClock clock = new ManualClock();
        private final ExponentialMovingAverages movingAverages = new ExponentialMovingAverages(clock);
    }

    private static class ManualClock extends Clock {
        private long tick;

        @Override
        public long getTick() {
            return tick;
        }
    }

    @Benchmark
    public Object perfUpdate() {
        movingAverages.update(nextValue);
        return movingAverages;
    }

    @Benchmark
    public double perfUpdateAndTick(Ticking state) {
        state.movingAverages.update(nextValue);
        state.clock.tick += TICK_INTERVAL;
        state.movingAverages.tickIfNecessary();
        return state.movingAverages.getM1Rate();
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(".*" + ExponentialMovingAveragesBenchmark.class.getSimpleName() + ".*")
                .warmupIterations(3)
                .measurementIterations(5)
                .threads(4)
                .forks(1)
                .build();

        new Runner(opt).run();
    }

}
