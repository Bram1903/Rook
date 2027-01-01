/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.request;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class WaitingRecordings {

    public static final long START_NANOS = TimeUnit.MINUTES.toNanos(2);
    public static final long SHADOW_NANOS = TimeUnit.MINUTES.toNanos(1);
    private static final long NO_END = Long.MAX_VALUE;

    private final Map<String, Waiting> byName = new ConcurrentHashMap<>();
    private final Map<UUID, Waiting> shadows = new ConcurrentHashMap<>();

    public void start(String name, RecordingRequest request, long nanos) {
        byName.put(key(name), new Waiting(name, request, nanos + START_NANOS, false));
    }

    public void shadow(UUID uniqueId, String name, RecordingRequest request) {
        shadows.put(uniqueId, new Waiting(name, request, NO_END, true));
    }

    public void left(UUID uniqueId, long nanos) {
        Waiting shadow = shadows.remove(uniqueId);
        if (shadow == null) {
            return;
        }
        Waiting next = new Waiting(shadow.name(), shadow.request(), nanos + SHADOW_NANOS, true);
        byName.put(key(shadow.name()), next);
    }

    public boolean cancel(String name) {
        return byName.remove(key(name)) != null;
    }

    public boolean cancelShadow(UUID uniqueId) {
        return shadows.remove(uniqueId) != null;
    }

    public @Nullable RecordingRequest take(String name, long nanos) {
        Waiting waiting = byName.remove(key(name));
        if (waiting == null || waiting.expired(nanos)) {
            return null;
        }
        return waiting.request();
    }

    public @Nullable Waiting waitingFor(String name, long nanos) {
        Waiting waiting = byName.get(key(name));
        if (waiting == null || waiting.expired(nanos)) {
            return null;
        }
        return waiting;
    }

    public boolean waitsFor(UUID uniqueId, String name, long nanos) {
        return shadows.containsKey(uniqueId) || waitingFor(name, nanos) != null;
    }

    public List<Waiting> waiting(long nanos) {
        byName.values().removeIf(waiting -> waiting.expired(nanos));
        return List.copyOf(byName.values());
    }

    public List<Waiting> shadows() {
        return List.copyOf(shadows.values());
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public record Waiting(String name, RecordingRequest request, long until, boolean shadow) {

        public long nanosLeft(long nanos) {
            if (until == NO_END) {
                return NO_END;
            }
            return Math.max(0, until - nanos);
        }

        boolean expired(long nanos) {
            return until != NO_END && nanos - until >= 0;
        }
    }
}
