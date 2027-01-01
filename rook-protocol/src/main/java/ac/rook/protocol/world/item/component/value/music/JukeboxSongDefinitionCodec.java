/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.music;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.jukebox.JukeboxSongDefinition;
import ac.rook.protocol.world.sound.SoundEvent;

public final class JukeboxSongDefinitionCodec implements Codec<JukeboxSongDefinition> {
    private static final NumberCodec FLOAT = new FloatCodec();
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final Codec<SoundEvent> sound;
    private final Codec<Text> description;

    public JukeboxSongDefinitionCodec(Codec<SoundEvent> sound, Codec<Text> description) {
        this.sound = sound;
        this.description = description;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = sound.skip(buffer, index, end);
        at = at < 0 ? -1 : description.skip(buffer, at, end);
        at = at < 0 ? -1 : FLOAT.skip(buffer, at, end);
        return at < 0 ? -1 : VAR_INT.skip(buffer, at, end);
    }

    @Override
    public JukeboxSongDefinition decode(Buffer buffer, int index) {
        int descriptionAt = sound.skip(buffer, index, buffer.length());
        int lengthAt = description.skip(buffer, descriptionAt, buffer.length());
        return new JukeboxSongDefinition(
                sound.decode(buffer, index),
                description.decode(buffer, descriptionAt),
                Float.intBitsToFloat((int) FLOAT.decode(buffer, lengthAt)),
                (int) VAR_INT.decode(buffer, lengthAt + Float.BYTES));
    }

    @Override
    public int encode(Buffer buffer, int index, JukeboxSongDefinition value) {
        int at = sound.encode(buffer, index, value.sound());
        at = description.encode(buffer, at, value.description());
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.lengthInSeconds()));
        return VAR_INT.encode(buffer, at, value.comparatorOutput());
    }
}
