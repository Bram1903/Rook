/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout.cleanup;

import ac.rook.core.RookLogger;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.storage.layout.file.DetailsFiles;
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.storage.object.ObjectStore;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.IsoFields;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

// compares every recording with what helps to find it, after somebody deleted some of it. One server does it each week
public final class WeeklyCheck {

    private static final String CHECKED = "checked/";
    private static final String STARTED = "-started";
    private static final Pattern MARK = Pattern.compile(CHECKED + "\\d{4}-W\\d{2}(" + STARTED + ")?");
    private static final Duration MAX_DURATION = Duration.ofHours(6);
    private static final Duration UNFINISHED = Duration.ofDays(1);
    private static final byte[] NOTHING = {};

    private final ObjectStore objects;
    private final DetailsFiles details;

    public WeeklyCheck(ObjectStore objects, DetailsFiles details) {
        this.objects = objects;
        this.details = details;
    }

    // again by another server where the one that started it did not finish
    public void run(Instant now) throws IOException {
        String week = CHECKED + week(now);
        Map<String, Instant> marks = marks();
        Instant started = marks.getOrDefault(week + STARTED, Instant.MIN);
        if (marks.containsKey(week) || started.isAfter(now.minus(MAX_DURATION))) {
            return;
        }
        objects.put(week + STARTED, NOTHING);
        check();
        objects.deleteUnfinished(now.minus(UNFINISHED));
        objects.put(week, NOTHING);
        for (String before : marks.keySet()) {
            objects.delete(before);
        }
        objects.delete(week + STARTED);
    }

    // all of them are deleted, so nothing somebody else put there is one
    private Map<String, Instant> marks() throws IOException {
        Map<String, Instant> marks = new HashMap<>();
        objects.list(CHECKED, mark -> {
            if (MARK.matcher(mark.key()).matches()) {
                marks.put(mark.key(), mark.modified());
            }
            return true;
        });
        return marks;
    }

    private void check() throws IOException {
        Set<String> names = keys(RecordingKeys.NAMES);
        int restored = 0;
        int deleted = 0;
        for (RecordingKind kind : RecordingKind.values()) {
            // listed before the recordings, so details without one had none
            Set<String> left = keys(RecordingKeys.days(kind));
            for (String key : keys(RecordingKeys.players(kind))) {
                Optional<RecordingId> recording = RecordingKeys.recording(key);
                if (recording.isEmpty()) {
                    continue;
                }
                boolean found =
                        left.remove(RecordingKeys.details(kind, recording.get().name()));
                restored += restore(recording.get(), found, names);
            }
            deleted += deleteDetails(left);
        }
        if (restored + deleted > 0) {
            RookLogger.LOG.info(
                    "Checked the recordings: restored the details of {}, deleted those of {}", restored, deleted);
        }
    }

    private int restore(RecordingId recording, boolean hasDetails, Set<String> names) throws IOException {
        String name = RecordingKeys.name(recording.name().player(), recording.player());
        if (names.add(name)) {
            objects.put(name, NOTHING);
        }
        return !hasDetails && details.readOrRestore(recording).isPresent() ? 1 : 0;
    }

    private int deleteDetails(Set<String> left) throws IOException {
        int deleted = 0;
        for (String key : left) {
            String file = key.substring(key.lastIndexOf('/') + 1);
            if (RecordingKeys.detailsName(file).isPresent()) {
                details.delete(key);
                deleted++;
            }
        }
        return deleted;
    }

    private Set<String> keys(String prefix) throws IOException {
        Set<String> keys = new HashSet<>();
        objects.list(prefix, object -> {
            keys.add(object.key());
            return true;
        });
        return keys;
    }

    private static String week(Instant now) {
        var day = now.atZone(ZoneOffset.UTC);
        return "%d-W%02d".formatted(day.get(IsoFields.WEEK_BASED_YEAR), day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }
}
