/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.details;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;

// the details of a recording as the file beside it
public final class DetailsJson {

    private static final String UNIQUE_ID = "uuid";
    private static final String BYTES = "bytes";
    private static final String ENTRIES = "entries";

    private DetailsJson() {}

    public static byte[] write(RecordingDetails details) {
        JsonObject entries = new JsonObject();
        details.entries().forEach(entries::addProperty);
        JsonObject json = new JsonObject();
        json.addProperty(UNIQUE_ID, details.uniqueId().toString());
        json.addProperty(BYTES, details.bytes());
        json.add(ENTRIES, entries);
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    // empty where it is damaged
    public static Optional<RecordingDetails> read(RecordingName name, RecordingKind kind, byte[] written) {
        try {
            JsonObject json = JsonParser.parseString(new String(written, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            SequencedMap<String, String> entries = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> entry :
                    json.get(ENTRIES).getAsJsonObject().entrySet()) {
                entries.put(entry.getKey(), entry.getValue().getAsString());
            }
            UUID uniqueId = UUID.fromString(json.get(UNIQUE_ID).getAsString());
            RecordingId recording = new RecordingId(name, kind, uniqueId);
            return Optional.of(new RecordingDetails(recording, json.get(BYTES).getAsLong(), entries));
        } catch (JsonParseException
                | IllegalStateException
                | IllegalArgumentException
                | UnsupportedOperationException
                | NullPointerException damaged) {
            return Optional.empty();
        }
    }
}
