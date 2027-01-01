/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation.level;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record PluginLevel(String check, int level, String plugin) {

    public static final EventType<PluginLevel> TYPE = EventType.of(
            "plugin-level",
            Field.text("check", PluginLevel::check),
            Field.number("level", PluginLevel::level),
            Field.text("plugin", PluginLevel::plugin));
}
