/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.details;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// the name of a saved recording. The word is the label of a manual one and why an automatic one was saved
public record RecordingName(String text, Instant start, String player, String word) {

    public static final String EXTENSION = ".rook";

    // the same on every server, or the recordings of a network would not sort by time
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);
    private static final int DAY_LENGTH = "yyyyMMdd".length();
    private static final Pattern SAVED = Pattern.compile("(\\d{8}-\\d{6})-(\\w+?)(?:-[0-9a-f]{8})?-([a-z]+)");

    // without the word, which is known once the recording ends
    public static String open(Instant start, String player, String id) {
        return STAMP.format(start) + "-" + player(player) + "-" + id;
    }

    public static String saved(String open, String word) {
        return open + "-" + word;
    }

    // empty for a file somebody renamed
    public static Optional<RecordingName> of(String text) {
        Matcher name = SAVED.matcher(text);
        if (!name.matches()) {
            return Optional.empty();
        }
        try {
            Instant start = LocalDateTime.parse(name.group(1), STAMP).toInstant(ZoneOffset.UTC);
            return Optional.of(new RecordingName(text, start, name.group(2), name.group(3)));
        } catch (DateTimeException invalid) {
            return Optional.empty();
        }
    }

    public static Optional<RecordingName> ofFile(String file) {
        return file.endsWith(EXTENSION) ? of(withoutExtension(file)) : Optional.empty();
    }

    public static String withoutExtension(String file) {
        return file.endsWith(EXTENSION) ? file.substring(0, file.length() - EXTENSION.length()) : file;
    }

    // a player's name as a file name can have it
    public static String player(String player) {
        return player.replaceAll("[^A-Za-z0-9_]", "_");
    }

    public static String day(Instant time) {
        return STAMP.format(time).substring(0, DAY_LENGTH);
    }

    public String day() {
        return text.substring(0, DAY_LENGTH);
    }

    public String file() {
        return text + EXTENSION;
    }
}
