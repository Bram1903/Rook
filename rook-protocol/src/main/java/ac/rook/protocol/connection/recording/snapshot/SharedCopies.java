/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording.snapshot;

import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

// one copy of what many connections have, such as the registries a server sends to every client. A copy is gone once no
// connection has it. Only for what a server sent: a client could fill it with values of its own
public final class SharedCopies<T> {

    private final int maxCopies;
    private final long maxSize;
    private final ToIntFunction<T> hash;
    private final BiPredicate<T, T> same;
    private final ToLongFunction<T> size;
    private final Map<Integer, Copy<T>> copies = new HashMap<>();

    public SharedCopies(int maxCopies, long maxSize, Content<T> content) {
        this.maxCopies = maxCopies;
        this.maxSize = maxSize;
        this.hash = content.hash();
        this.same = content.same();
        this.size = content.size();
    }

    // the hash and the comparison run on the caller's thread alone, as both walk the whole value
    public T share(T value) {
        Integer key = hash.applyAsInt(value);
        T copy = find(key);
        if (copy != null) {
            return same.test(copy, value) ? copy : value;
        }
        add(key, value, size.applyAsLong(value));
        return value;
    }

    private synchronized @Nullable T find(Integer key) {
        Copy<T> copy = copies.get(key);
        return copy == null ? null : copy.get();
    }

    private synchronized void add(Integer key, T value, long valueSize) {
        Copy<T> present = copies.get(key);
        if (present != null && present.get() != null) {
            return;
        }
        copies.remove(key);
        if (copies.size() >= maxCopies || size() + valueSize > maxSize) {
            copies.values().removeIf(copy -> copy.get() == null);
        }
        if (copies.size() < maxCopies && size() + valueSize <= maxSize) {
            copies.put(key, new Copy<>(value, valueSize));
        }
    }

    private long size() {
        long total = 0;
        for (Copy<T> copy : copies.values()) {
            total += copy.size;
        }
        return total;
    }

    public record Content<T>(ToIntFunction<T> hash, BiPredicate<T, T> same, ToLongFunction<T> size) {}

    private static final class Copy<T> extends WeakReference<T> {

        private final long size;

        private Copy(T value, long size) {
            super(value);
            this.size = size;
        }
    }
}
