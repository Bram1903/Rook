/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.holder;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.sent.CheckedNumberCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class HolderCodec<E extends RegistryEntry, D> implements Codec<Holder<E, D>>, NumberedCodec<E> {
    private static final NumberCodec ID = new VarIntCodec();
    private static final NumberCodec CHECKED = new CheckedNumberCodec(ID);
    private static final int IN_PLACE = 0;

    private final Registry<E> registry;
    private final @Nullable Codec<D> definition;

    private HolderCodec(Registry<E> registry, @Nullable Codec<D> definition) {
        this.registry = registry;
        this.definition = definition;
    }

    // an entry is sent one higher, so that 0 says its definition follows
    public static <E extends RegistryEntry, D> HolderCodec<E, D> inPlace(Registry<E> registry, Codec<D> definition) {
        return new HolderCodec<>(registry, definition);
    }

    // an entry is sent one higher, and a definition in its place is rejected once read
    public static <E extends RegistryEntry, D> HolderCodec<E, D> withoutDefinition(Registry<E> registry) {
        return new HolderCodec<>(registry, null);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = ID.skip(buffer, index, end);
        if (next < 0) {
            return -1;
        }
        long sent = ID.decode(buffer, index);
        if (definition != null && sent == IN_PLACE) {
            return definition.skip(buffer, next, end);
        }
        return entry(sent) == null ? -1 : next;
    }

    @Override
    public Holder<E, D> decode(Buffer buffer, int index) {
        long sent = ID.decode(buffer, index);
        if (definition != null && sent == IN_PLACE) {
            return Holder.direct(definition.decode(buffer, ID.skip(buffer, index, buffer.length())));
        }
        E entry = entry(sent);
        if (entry == null) {
            throw new IllegalStateException("Unknown entry id sent as " + sent);
        }
        return Holder.reference(entry);
    }

    @Override
    public int encode(Buffer buffer, int index, Holder<E, D> value) {
        E entry = value.entry();
        if (entry == null) {
            if (definition == null) {
                throw new IllegalArgumentException("Cannot send a definition in place of an entry in this release");
            }
            return definition.encode(
                    buffer, ID.encode(buffer, index, IN_PLACE), Objects.requireNonNull(value.definition()));
        }
        return ID.encode(buffer, index, writtenId(entry) + 1L);
    }

    @Override
    public long number(Buffer buffer, int index) {
        long sent = ID.decode(buffer, index);
        if (definition != null && sent == IN_PLACE) {
            return NO_NUMBER;
        }
        return sent - 1;
    }

    @Override
    public int encodeNumber(Buffer buffer, int index, long number) {
        if (number < 0) {
            throw new IllegalArgumentException("Unknown registry id " + number);
        }
        return CHECKED.encode(buffer, index, number + 1);
    }

    @Override
    public long numberOf(@Nullable E value) {
        if (value == null) {
            return NO_NUMBER;
        }
        return writtenId(value);
    }

    @Override
    public @Nullable E valueOf(long number) {
        return number < 0 || number > Integer.MAX_VALUE ? null : registry.byId((int) number);
    }

    private @Nullable E entry(long sent) {
        long id = sent - 1;
        return id < 0 || id > Integer.MAX_VALUE ? null : registry.byId((int) id);
    }

    // the first entry stands in for one this release or server does not have
    private int writtenId(E entry) {
        int id = registry.idOf(entry);
        if (id >= 0) {
            return id;
        }
        if (registry.size() == 0) {
            throw new IllegalArgumentException("No id for " + entry.identifier() + " in this release");
        }
        return 0;
    }
}
