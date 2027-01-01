/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.effect;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.NumberKind;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.item.jukebox.JukeboxSong;
import org.jspecify.annotations.Nullable;

// a number, which is the id of a song where the event plays one
record LevelEventDataFieldCodec(FieldCodec number, Registry<JukeboxSong> songs) implements FieldCodec {

    // LevelEventHandler.levelEvent plays nothing for an id without a song
    int sentTo(LevelEventDataFieldCodec target, int song) {
        JukeboxSong entry = songs.byId(song);
        return entry == null ? song : target.songs.idOf(entry);
    }

    @Override
    public long fields() {
        return number.fields();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return number.skip(buffer, index, end);
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        number.decode(buffer, index, end, values);
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        return number.encode(buffer, index, values);
    }

    @Override
    public int fixedSize() {
        return number.fixedSize();
    }

    @Override
    public @Nullable NumberKind kind() {
        return number.kind();
    }
}
