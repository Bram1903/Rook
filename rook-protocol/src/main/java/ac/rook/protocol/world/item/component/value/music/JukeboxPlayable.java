/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.music;

import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.item.jukebox.JukeboxSong;
import ac.rook.protocol.world.item.jukebox.JukeboxSongDefinition;

public record JukeboxPlayable(Holder<JukeboxSong, JukeboxSongDefinition> song, boolean showInTooltip) {
    public static JukeboxPlayable of(Holder<JukeboxSong, JukeboxSongDefinition> song) {
        return new JukeboxPlayable(song, true);
    }

    public JukeboxPlayable withShowInTooltip(boolean showInTooltip) {
        return new JukeboxPlayable(song, showInTooltip);
    }
}
