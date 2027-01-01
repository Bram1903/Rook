/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.combine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;

public final class CombineBuffer<T> {

    private final BinaryOperator<T> combine;
    private final Consumer<T> send;
    private final ObjIntConsumer<Runnable> delay;
    private final Map<Object, T> pending = new ConcurrentHashMap<>();

    public CombineBuffer(BinaryOperator<T> combine, Consumer<T> send, ObjIntConsumer<Runnable> delay) {
        this.combine = combine;
        this.send = send;
        this.delay = delay;
    }

    public void add(Object key, T value, int millis) {
        if (millis <= 0) {
            delay.accept(() -> send.accept(value), 0);
            return;
        }
        T combined = pending.merge(key, value, combine);
        boolean firstOfKey = combined == value;
        if (firstOfKey) {
            delay.accept(() -> send(key), millis);
        }
    }

    public void flush(Predicate<T> matching) {
        pending.forEach((key, value) -> {
            if (matching.test(value)) {
                send(key);
            }
        });
    }

    public void flush() {
        flush(_ -> true);
    }

    private void send(Object key) {
        T value = pending.remove(key);
        if (value != null) {
            send.accept(value);
        }
    }
}
