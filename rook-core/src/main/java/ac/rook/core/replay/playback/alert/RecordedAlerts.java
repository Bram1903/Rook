/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.alert;

import ac.rook.core.replay.recording.RecordingSource;
import lombok.Getter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class RecordedAlerts {

    private static final long LEAD_NANOS = TimeUnit.SECONDS.toNanos(3);

    private final NavigableMap<Long, List<RecordedAlert>> byTime;

    @Getter
    private final List<RecordedAlert.Flags> firstFlags;

    private RecordedAlerts(List<RecordedAlert> alerts) {
        this.byTime =
                alerts.stream().collect(Collectors.groupingBy(RecordedAlert::nanos, TreeMap::new, Collectors.toList()));
        this.firstFlags = firstFlags(alerts);
    }

    public static RecordedAlerts read(RecordingSource source) throws IOException {
        return new RecordedAlerts(AlertHistory.read(source));
    }

    public List<RecordedAlert> between(long after, long to) {
        return in(byTime.subMap(after, false, to, true)).toList();
    }

    public Optional<RecordedAlert.Flags> nextFlag(long after) {
        return firstFlags.stream().filter(flag -> flag.nanos() > after).findFirst();
    }

    public Optional<Long> nextSeekTime(long nanos) {
        return firstFlags.stream()
                .map(RecordedAlerts::seekTime)
                .filter(time -> time > nanos)
                .findFirst();
    }

    public static long seekTime(RecordedAlert alert) {
        return Math.max(0, alert.nanos() - LEAD_NANOS);
    }

    private static List<RecordedAlert.Flags> firstFlags(List<RecordedAlert> alerts) {
        List<RecordedAlert.Flags> first = new ArrayList<>();
        Map<List<String>, Long> last = new HashMap<>();
        flags(alerts.stream()).forEach(flag -> {
            Long previous = last.put(List.of(flag.source(), flag.check()), flag.nanos());
            if (previous == null || flag.nanos() - previous > LEAD_NANOS) {
                first.add(flag);
            }
        });
        return List.copyOf(first);
    }

    private static Stream<RecordedAlert> in(NavigableMap<Long, List<RecordedAlert>> alerts) {
        return alerts.values().stream().flatMap(List::stream);
    }

    private static Stream<RecordedAlert.Flags> flags(Stream<RecordedAlert> alerts) {
        return alerts.filter(RecordedAlert.Flags.class::isInstance).map(RecordedAlert.Flags.class::cast);
    }
}
