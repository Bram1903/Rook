/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record PluginEntry(
        String plugin, Type type, String source, String name, String details, int level, Map<String, String> data) {

    public static final String DETAILS = "details";
    public static final String DATA = "data";
    public static final EventType<PluginEntry> TYPE = EventType.of(
            "plugin-entry",
            Field.text("plugin", PluginEntry::plugin),
            Field.text("type", entry -> entry.type().name()),
            Field.text("source", PluginEntry::source),
            Field.text("name", PluginEntry::name),
            Field.text(DETAILS, PluginEntry::details),
            Field.number("level", PluginEntry::level),
            Field.entries(DATA, PluginEntry::data));

    public PluginEntry {
        data = Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }

    public enum Type {
        FLAG,
        EVENT,
        CHAT,
        HIDDEN
    }
}
