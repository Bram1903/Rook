/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout.search;

import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.storage.object.ObjectStore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

// goes back from the last day, and by the hour through a day with many, so it never lists all of them
final class NewestRecordings {

    private static final int MAX_PER_DAY = 1000;
    private static final int LAST_HOUR = 23;

    private final ObjectStore objects;

    NewestRecordings(ObjectStore objects) {
        this.objects = objects;
    }

    List<Found> find(int max) throws IOException {
        List<Found> found = new ArrayList<>();
        for (String day : days().descendingSet()) {
            if (found.size() >= max) {
                break;
            }
            addDay(day, max, found);
        }
        found.sort(Comparator.comparing((Found each) -> each.name().text()).reversed());
        return found.size() > max ? found.subList(0, max) : found;
    }

    private TreeSet<String> days() throws IOException {
        TreeSet<String> days = new TreeSet<>();
        for (RecordingKind kind : RecordingKind.values()) {
            days.addAll(objects.folders(RecordingKeys.days(kind)));
        }
        return days;
    }

    private void addDay(String day, int max, List<Found> found) throws IOException {
        List<Found> ofDay = new ArrayList<>();
        if (collect(day, "", MAX_PER_DAY, ofDay)) {
            found.addAll(ofDay);
            return;
        }
        for (int hour = LAST_HOUR; hour >= 0 && found.size() < max; hour--) {
            collect(day, "%s-%02d".formatted(day, hour), Integer.MAX_VALUE, found);
        }
    }

    // false where there are more
    private boolean collect(String day, String start, int max, List<Found> into) throws IOException {
        for (RecordingKind kind : RecordingKind.values()) {
            objects.list(RecordingKeys.day(kind, day) + start, object -> {
                RecordingKeys.detailsName(object.name()).ifPresent(name -> into.add(new Found(name, kind)));
                return into.size() <= max;
            });
            if (into.size() > max) {
                return false;
            }
        }
        return true;
    }

    record Found(RecordingName name, RecordingKind kind) {}
}
