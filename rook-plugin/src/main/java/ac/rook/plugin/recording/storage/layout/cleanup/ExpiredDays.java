/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout.cleanup;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.storage.layout.file.DetailsFiles;
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.storage.object.ObjectStore;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// deletes the automatic recordings of whole days. Several servers may do it at once
public final class ExpiredDays {

    private final ObjectStore objects;
    private final DetailsFiles details;

    public ExpiredDays(ObjectStore objects, DetailsFiles details) {
        this.objects = objects;
        this.details = details;
    }

    public int deleteBefore(Instant oldest) throws IOException {
        String first = RecordingName.day(oldest);
        int deleted = 0;
        for (String day : objects.folders(RecordingKeys.days(RecordingKind.AUTOMATIC))) {
            if (day.compareTo(first) < 0) {
                deleted += deleteDay(day);
            }
        }
        return deleted;
    }

    private int deleteDay(String day) throws IOException {
        List<RecordingName> names = new ArrayList<>();
        objects.list(RecordingKeys.day(RecordingKind.AUTOMATIC, day), object -> {
            RecordingKeys.detailsName(object.name())
                    .filter(name -> name.day().equals(day))
                    .ifPresent(names::add);
            return true;
        });
        int deleted = 0;
        for (RecordingName name : names) {
            Optional<RecordingDetails> read = details.read(RecordingKind.AUTOMATIC, name);
            if (read.isPresent()) {
                objects.delete(RecordingKeys.file(read.get().id()));
                details.delete(read.get().id());
                deleted++;
            } else {
                // the weekly check writes them again where the recording is still there
                objects.delete(RecordingKeys.details(RecordingKind.AUTOMATIC, name));
            }
        }
        return deleted;
    }
}
