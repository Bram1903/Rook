/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.sent.CheckedNumberCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.registry.Registry;
import org.jspecify.annotations.Nullable;

public final class SoundEventHolderCodec implements Codec<SoundEvent>, NumberedCodec<SoundEvent> {
    private static final NumberCodec ID = new VarIntCodec();
    private static final NumberCodec CHECKED = new CheckedNumberCodec(ID);
    private static final int IN_PLACE = 0;

    private final Registry<SoundEvent> registry;
    private final Codec<SoundEvent> inPlace;

    // a sound sent in place still has its identifier, so it is the same entry as one sent by its id
    public SoundEventHolderCodec(Registry<SoundEvent> registry, Codec<SoundEvent> inPlace) {
        this.registry = registry;
        this.inPlace = inPlace;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = ID.skip(buffer, index, end);
        if (next < 0) {
            return -1;
        }
        long sent = ID.decode(buffer, index);
        if (sent == IN_PLACE) {
            return inPlace.skip(buffer, next, end);
        }
        return sent < 0 || sent > Integer.MAX_VALUE || registry.byId((int) sent - 1) == null ? -1 : next;
    }

    @Override
    public SoundEvent decode(Buffer buffer, int index) {
        long sent = ID.decode(buffer, index);
        if (sent == IN_PLACE) {
            return inPlace.decode(buffer, ID.skip(buffer, index, buffer.length()));
        }
        SoundEvent entry = registry.byId((int) sent - 1);
        if (entry == null) {
            throw new IllegalStateException("Unknown entry id " + (sent - 1));
        }
        return entry;
    }

    @Override
    public int encode(Buffer buffer, int index, SoundEvent value) {
        int id = registry.idOf(value);
        if (id < 0) {
            return inPlace.encode(buffer, ID.encode(buffer, index, IN_PLACE), value);
        }
        return ID.encode(buffer, index, id + 1L);
    }

    @Override
    public NumberedCodec<SoundEvent> numbered() {
        return this;
    }

    // the id is sent one higher, so that 0 says the sound follows in place
    @Override
    public long number(Buffer buffer, int index) {
        long sent = ID.decode(buffer, index);
        return sent == IN_PLACE ? NO_NUMBER : sent - 1;
    }

    @Override
    public int encodeNumber(Buffer buffer, int index, long number) {
        if (number < 0) {
            throw new IllegalArgumentException("Unknown registry id " + number);
        }
        return CHECKED.encode(buffer, index, number + 1);
    }

    @Override
    public long numberOf(@Nullable SoundEvent value) {
        if (value == null) {
            return NO_NUMBER;
        }
        int id = registry.idOf(value);
        return id < 0 ? NO_NUMBER : id;
    }

    @Override
    public @Nullable SoundEvent valueOf(long number) {
        return number < 0 || number > Integer.MAX_VALUE ? null : registry.byId((int) number);
    }
}
