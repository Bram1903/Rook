/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.combine;

import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;

// sends the first of a key soon, and what follows combined, once in each interval
public final class IntervalBuffer<T> {

    private static final int FIRST_MILLIS = 1_000;

    private final BinaryOperator<T> combine;
    private final Consumer<T> send;
    private final ObjIntConsumer<Runnable> delay;
    private final Map<Object, Interval<T>> intervals = new ConcurrentHashMap<>();

    public IntervalBuffer(BinaryOperator<T> combine, Consumer<T> send, ObjIntConsumer<Runnable> delay) {
        this.combine = combine;
        this.send = send;
        this.delay = delay;
    }

    public void add(Object key, T value, int millis) {
        if (millis <= 0) {
            delay.accept(() -> send.accept(value), 0);
            return;
        }
        Interval<T> first = new Interval<>(value, millis);
        if (intervals.merge(key, first, this::combine) == first) {
            delay.accept(() -> end(key), Math.min(millis, FIRST_MILLIS));
        }
    }

    public void flush(Predicate<T> matching) {
        intervals.forEach((key, interval) -> {
            if (interval.pending != null && matching.test(interval.pending)) {
                send(key);
            }
        });
    }

    public void flush() {
        flush(_ -> true);
    }

    private Interval<T> combine(Interval<T> before, Interval<T> latest) {
        T both = before.pending == null ? latest.pending : combine.apply(before.pending, latest.pending);
        return new Interval<>(both, latest.millis);
    }

    private void end(Object key) {
        Interval<T> next = send(key);
        if (next != null) {
            delay.accept(() -> end(key), next.millis);
        }
    }

    // the interval that starts, and null where nothing was pending
    private @Nullable Interval<T> send(Object key) {
        Interval<T> ended = intervals.get(key);
        if (ended == null) {
            return null;
        }
        if (ended.pending == null) {
            return intervals.remove(key, ended) ? null : send(key);
        }
        Interval<T> next = new Interval<>(null, ended.millis);
        if (!intervals.replace(key, ended, next)) {
            return send(key);
        }
        send.accept(ended.pending);
        return next;
    }

    private record Interval<T>(@Nullable T pending, int millis) {}
}
