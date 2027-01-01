/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout.file;

import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

// where each file of the storage is
public final class RecordingKeys {

    public static final String NAMES = "names/";

    private static final String JSON = ".json";
    private static final int PARTS = 4;

    private RecordingKeys() {}

    public static String players(RecordingKind kind) {
        return folder(kind) + "players/";
    }

    public static String player(RecordingKind kind, UUID player) {
        return players(kind) + player + "/";
    }

    public static String file(RecordingId recording) {
        return player(recording.kind(), recording.player()) + recording.name().file();
    }

    public static String days(RecordingKind kind) {
        return folder(kind) + "days/";
    }

    public static String day(RecordingKind kind, String day) {
        return days(kind) + day + "/";
    }

    public static String details(RecordingKind kind, RecordingName name) {
        return day(kind, name.day()) + name.text() + JSON;
    }

    // a player's name in any case
    public static String name(String player) {
        return NAMES + RecordingName.player(player).toLowerCase(Locale.ROOT) + "/";
    }

    public static String name(String player, UUID uniqueId) {
        return name(player) + uniqueId;
    }

    // empty for a file that is not a recording of Rook
    public static Optional<RecordingId> recording(String key) {
        String[] parts = key.split("/");
        if (parts.length != PARTS) {
            return Optional.empty();
        }
        RecordingKind kind =
                key.startsWith(folder(RecordingKind.MANUAL)) ? RecordingKind.MANUAL : RecordingKind.AUTOMATIC;
        return uniqueId(parts[2])
                .flatMap(player -> RecordingName.ofFile(parts[3]).map(name -> new RecordingId(name, kind, player)));
    }

    // empty for a file that is not the details of one
    public static Optional<RecordingName> detailsName(String file) {
        return file.endsWith(JSON)
                ? RecordingName.of(file.substring(0, file.length() - JSON.length()))
                : Optional.empty();
    }

    public static Optional<UUID> uniqueId(String text) {
        try {
            return Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException other) {
            return Optional.empty();
        }
    }

    private static String folder(RecordingKind kind) {
        return switch (kind) {
            case MANUAL -> "manual/";
            case AUTOMATIC -> "automatic/";
        };
    }
}
