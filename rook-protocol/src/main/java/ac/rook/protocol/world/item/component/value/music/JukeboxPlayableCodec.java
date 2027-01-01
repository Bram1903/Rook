/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.music;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.item.jukebox.JukeboxSong;
import ac.rook.protocol.world.item.jukebox.JukeboxSongDefinition;

public final class JukeboxPlayableCodec implements Codec<JukeboxPlayable> {
    private static final NumberCodec FLAG = new BooleanCodec();

    private final Codec<Holder<JukeboxSong, JukeboxSongDefinition>> song;
    private final boolean showInTooltip;

    // through 1.21.4 a flag of the tooltip follows the song
    public JukeboxPlayableCodec(Codec<Holder<JukeboxSong, JukeboxSongDefinition>> song, boolean showInTooltip) {
        this.song = song;
        this.showInTooltip = showInTooltip;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = song.skip(buffer, index, end);
        return at < 0 || !showInTooltip ? at : FLAG.skip(buffer, at, end);
    }

    @Override
    public JukeboxPlayable decode(Buffer buffer, int index) {
        JukeboxPlayable playable = JukeboxPlayable.of(song.decode(buffer, index));
        if (!showInTooltip) {
            return playable;
        }
        int flagAt = song.skip(buffer, index, buffer.length());
        return playable.withShowInTooltip(FLAG.decode(buffer, flagAt) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, JukeboxPlayable value) {
        int at = song.encode(buffer, index, value.song());
        return showInTooltip ? FLAG.encode(buffer, at, value.showInTooltip() ? 1 : 0) : at;
    }
}
