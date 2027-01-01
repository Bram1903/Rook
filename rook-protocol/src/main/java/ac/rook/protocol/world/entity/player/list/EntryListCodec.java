/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.list;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public record EntryListCodec<E>(Function<UUID, E> entry, Function<E, UUID> profileId, List<EntryPart<E, ?>> parts)
        implements Codec<List<E>> {
    private static final NumberCodec COUNT = new VarIntCodec();
    private static final Codec<UUID> PROFILE_ID = new UuidCodec();

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = COUNT.skip(buffer, index, end);
        if (at < 0 || COUNT.decode(buffer, index) < 0) {
            return -1;
        }
        long entries = COUNT.decode(buffer, index);
        for (long read = 0; read < entries && at >= 0; read++) {
            at = PROFILE_ID.skip(buffer, at, end);
            for (int part = 0; part < parts.size() && at >= 0; part++) {
                at = parts.get(part).skip(buffer, at, end);
            }
        }
        return at;
    }

    @Override
    public List<E> decode(Buffer buffer, int index) {
        int entries = (int) COUNT.decode(buffer, index);
        int at = COUNT.skip(buffer, index, buffer.length());
        List<E> decoded = new ArrayList<>();
        for (int read = 0; read < entries; read++) {
            E next = entry.apply(PROFILE_ID.decode(buffer, at));
            at = PROFILE_ID.skip(buffer, at, buffer.length());
            for (EntryPart<E, ?> part : parts) {
                next = part.read(next, buffer, at);
                at = part.skip(buffer, at, buffer.length());
            }
            decoded.add(next);
        }
        return Collections.unmodifiableList(decoded);
    }

    // decodes nothing but the ids. The sink gets where each part of the entry starts, in an array used again
    public void walk(Buffer buffer, int index, EntrySink sink) {
        int entries = (int) COUNT.decode(buffer, index);
        int at = COUNT.skip(buffer, index, buffer.length());
        int[] starts = new int[parts.size()];
        for (int read = 0; read < entries; read++) {
            UUID id = PROFILE_ID.decode(buffer, at);
            at = PROFILE_ID.skip(buffer, at, buffer.length());
            for (int part = 0; part < starts.length; part++) {
                starts[part] = at;
                at = parts.get(part).skip(buffer, at, buffer.length());
            }
            sink.entry(id, starts);
        }
    }

    public interface EntrySink {

        void entry(UUID profileId, int[] partStarts);
    }

    @Override
    public int encode(Buffer buffer, int index, List<E> value) {
        int at = COUNT.encode(buffer, index, value.size());
        for (E next : value) {
            at = PROFILE_ID.encode(buffer, at, profileId.apply(next));
            for (EntryPart<E, ?> part : parts) {
                at = part.write(buffer, at, next);
            }
        }
        return at;
    }
}
