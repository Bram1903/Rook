/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.save;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;

public record PluginSave(String plugin, String reason) {

    private static final String BY = "saved.by";
    private static final String FOR = "saved.for";

    public static Optional<PluginSave> of(Map<String, String> entries) {
        String plugin = entries.get(BY);
        String reason = entries.get(FOR);
        return plugin == null || reason == null ? Optional.empty() : Optional.of(new PluginSave(plugin, reason));
    }

    public SequencedMap<String, String> entries() {
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        entries.put(BY, plugin);
        entries.put(FOR, reason);
        return entries;
    }
}
