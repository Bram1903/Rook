/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording;

import ac.rook.core.recording.save.PluginSave;
import org.bukkit.plugin.Plugin;

public final class PluginSaves {

    private static final int MAX_REASON = 256;

    private PluginSaves() {}

    public static PluginSave of(Plugin plugin, String reason) {
        if (reason.isBlank() || reason.length() > MAX_REASON) {
            throw new IllegalArgumentException(
                    "A reason must have 1 to " + MAX_REASON + " characters, not \"" + reason + "\"");
        }
        return new PluginSave(plugin.getName(), reason);
    }
}
