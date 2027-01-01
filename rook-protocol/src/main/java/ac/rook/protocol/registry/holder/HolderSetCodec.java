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
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.tag.TagKey;

import java.util.ArrayList;
import java.util.List;

public final class HolderSetCodec<E extends RegistryEntry> implements Codec<HolderSet<E>> {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int NAMED_SET = 0;

    private final Registry<E> registry;
    private final Codec<Identifier> tag;

    public HolderSetCodec(Registry<E> registry, Codec<Identifier> tag) {
        this.registry = registry;
        this.tag = tag;
    }

    // a tag is sent by its identifier, which this side cannot check against the tags of a connection
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long sent = VAR_INT.decode(buffer, index);
        if (sent == NAMED_SET) {
            return tag.skip(buffer, at, end);
        }
        if (sent < 0) {
            return -1;
        }
        for (long entry = 1; entry < sent && at >= 0; entry++) {
            int next = VAR_INT.skip(buffer, at, end);
            at = next < 0 || registry.byId((int) VAR_INT.decode(buffer, at)) == null ? -1 : next;
        }
        return at;
    }

    @Override
    public HolderSet<E> decode(Buffer buffer, int index) {
        int sent = (int) VAR_INT.decode(buffer, index);
        int at = VAR_INT.skip(buffer, index, buffer.length());
        if (sent == NAMED_SET) {
            return HolderSet.of(new TagKey<>(tag.decode(buffer, at)));
        }
        List<E> entries = new ArrayList<>();
        for (int entry = 1; entry < sent; entry++) {
            E read = registry.byId((int) VAR_INT.decode(buffer, at));
            if (read == null) {
                throw new IllegalStateException("Cannot read a set of entries before it is checked");
            }
            entries.add(read);
            at = VAR_INT.skip(buffer, at, buffer.length());
        }
        return HolderSet.of(entries);
    }

    @Override
    public int encode(Buffer buffer, int index, HolderSet<E> value) {
        TagKey<E> named = value.tag();
        if (named != null) {
            return tag.encode(buffer, VAR_INT.encode(buffer, index, NAMED_SET), named.identifier());
        }
        List<E> known = known(value.entries());
        int at = VAR_INT.encode(buffer, index, known.size() + 1L);
        for (E entry : known) {
            at = VAR_INT.encode(buffer, at, registry.idOf(entry));
        }
        return at;
    }

    // nothing on the other side can be an entry it does not have, so a set without it means the same
    private List<E> known(List<E> entries) {
        List<E> known = new ArrayList<>(entries.size());
        for (E entry : entries) {
            if (registry.contains(entry)) {
                known.add(entry);
            }
        }
        return known;
    }
}
