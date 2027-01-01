/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording;

import ac.rook.api.recording.entry.RookChatEntry;
import ac.rook.api.recording.entry.RookEventEntry;
import ac.rook.api.recording.entry.RookFlagEntry;
import ac.rook.api.recording.entry.RookRecordingEntry;
import ac.rook.core.recording.PluginEntry;

public final class RecordingEntries {

    private RecordingEntries() {}

    public static PluginEntry of(String plugin, RookRecordingEntry entry) {
        return switch (entry) {
            case RookFlagEntry flag ->
                stored(plugin, flag, PluginEntry.Type.FLAG, flag.check(), flag.details(), flag.violations());
            case RookEventEntry event -> {
                PluginEntry.Type type = event.hidden() ? PluginEntry.Type.HIDDEN : PluginEntry.Type.EVENT;
                yield stored(plugin, event, type, event.name(), event.details(), 1);
            }
            case RookChatEntry chat -> stored(plugin, chat, PluginEntry.Type.CHAT, chat.sender(), chat.message(), 1);
            default -> throw new IllegalArgumentException("Invalid recording entry: " + entry);
        };
    }

    private static PluginEntry stored(
            String plugin, RookRecordingEntry entry, PluginEntry.Type type, String name, String details, int level) {
        String source = entry.source().isEmpty() ? plugin : entry.source();
        return new PluginEntry(plugin, type, source, name, details, level, entry.data());
    }

    public static RookRecordingEntry of(PluginEntry entry) {
        RookRecordingEntry.Builder<?> builder = switch (entry.type()) {
            case FLAG ->
                RookRecordingEntry.flag(entry.name()).details(entry.details()).violations(entry.level());
            case EVENT -> RookRecordingEntry.event(entry.name()).details(entry.details());
            case HIDDEN ->
                RookRecordingEntry.event(entry.name()).details(entry.details()).hidden();
            case CHAT -> RookRecordingEntry.chat(entry.name(), entry.details());
        };
        builder.source(entry.source());
        entry.data().forEach(builder::data);
        return builder.build();
    }
}
