/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.event;

import ac.rook.api.recording.event.RookRecordingDiscardEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.api.recording.PluginSaves;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public final class PaperRecordingDiscardEvent extends PaperUserEvent implements RookRecordingDiscardEvent {

    private @Nullable PluginSave save;

    public PaperRecordingDiscardEvent(RookUser user) {
        super(user);
    }

    @Override
    public void save(Plugin plugin, String reason) {
        PluginSave another = PluginSaves.of(plugin, reason);
        if (save == null) {
            save = another;
        }
    }

    @Override
    public boolean saved() {
        return save != null;
    }

    public Optional<PluginSave> pluginSave() {
        return Optional.ofNullable(save);
    }
}
