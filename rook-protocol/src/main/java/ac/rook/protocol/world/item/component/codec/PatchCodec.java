/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.CheckedEnds;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.component.ResolvedComponent;
import ac.rook.protocol.world.item.stack.ComponentStack;
import ac.rook.protocol.world.item.stack.PatchEntries;
import ac.rook.protocol.world.item.stack.patch.AddedEntry;
import ac.rook.protocol.world.item.stack.patch.EncodedValue;
import ac.rook.protocol.world.item.stack.patch.PatchEntry;
import ac.rook.protocol.world.item.stack.patch.Removal;

import java.util.ArrayList;
import java.util.List;

public final class PatchCodec {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final ProtocolComponents components;
    private final boolean delimited;

    public PatchCodec(ProtocolComponents components, boolean delimited) {
        this.components = components;
        this.delimited = delimited;
    }

    public int skip(Buffer buffer, int index, int end) {
        int removedAt = VAR_INT.skip(buffer, index, end);
        int at = removedAt < 0 ? -1 : VAR_INT.skip(buffer, removedAt, end);
        if (at < 0) {
            return -1;
        }
        int added = (int) VAR_INT.decode(buffer, index);
        int removed = (int) VAR_INT.decode(buffer, removedAt);
        // vanilla writes both from one map, which has each component once
        if (added < 0 || removed < 0 || (long) added + removed > components.count()) {
            return -1;
        }
        for (int entry = 0; entry < added && at >= 0; entry++) {
            at = skipAdded(buffer, at, end);
        }
        for (int entry = 0; entry < removed && at >= 0; entry++) {
            at = skipRemoved(buffer, at, end);
        }
        return at;
    }

    public int skipAdded(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        ResolvedComponent<?> component = at < 0 ? null : components.byId((int) VAR_INT.decode(buffer, index));
        if (component == null) {
            return -1;
        }
        if (!delimited) {
            return skipValue(component.codec(), buffer, at, end);
        }
        int start = VAR_INT.skip(buffer, at, end);
        long length = start < 0 ? -1 : VAR_INT.decode(buffer, at);
        if (length < 0 || length > end - start) {
            return -1;
        }
        int stop = start + (int) length;
        return skipValue(component.codec(), buffer, start, stop) < 0 ? -1 : stop;
    }

    // a value is walked for the check, for each stack around it and once more to read it
    private static int skipValue(Codec<?> codec, Buffer buffer, int index, int end) {
        CheckedEnds checked = buffer.checkedEnds();
        int known = checked.end(index, codec);
        if (known >= 0 && known <= end) {
            return known;
        }
        int place = checked.open(index);
        int at = codec.skip(buffer, index, end);
        checked.close(place, at, codec);
        return at;
    }

    private int skipRemoved(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        return at < 0 || !components.contains((int) VAR_INT.decode(buffer, index)) ? -1 : at;
    }

    public PatchEntries decode(Buffer buffer, int index) {
        if (buffer.nestedStackEnds() != null) {
            return decodeCopied(buffer, index);
        }
        return decodeCopied(Buffer.copyOf(buffer, index, skip(buffer, index, buffer.length())), 0);
    }

    private PatchEntries decodeCopied(Buffer copy, int index) {
        int removedAt = VAR_INT.skip(copy, index, copy.length());
        int at = VAR_INT.skip(copy, removedAt, copy.length());
        int added = (int) VAR_INT.decode(copy, index);
        int removed = (int) VAR_INT.decode(copy, removedAt);
        List<PatchEntry> entries = new ArrayList<>();
        at = decodeAdded(copy, at, added, entries);
        for (int entry = 0; entry < removed; entry++) {
            int id = (int) VAR_INT.decode(copy, at);
            entries.add(new Removal(id, components.byId(id)));
            at = VAR_INT.skip(copy, at, copy.length());
        }
        return PatchEntries.of(entries);
    }

    private int decodeAdded(Buffer copy, int index, int added, List<PatchEntry> entries) {
        int at = index;
        for (int entry = 0; entry < added; entry++) {
            int valueAt = VAR_INT.skip(copy, at, copy.length());
            ResolvedComponent<?> component = components.byId((int) VAR_INT.decode(copy, at));
            if (component == null) {
                throw new IllegalStateException("Cannot read a patch before it is checked");
            }
            int start = valueAt;
            int bound = copy.length();
            if (delimited) {
                start = VAR_INT.skip(copy, valueAt, bound);
                bound = start + (int) VAR_INT.decode(copy, valueAt);
            }
            int stop = skipValue(component.codec(), copy, start, bound);
            entries.add(new EncodedValue(component, copy, start, stop));
            at = delimited ? bound : stop;
        }
        return at;
    }

    public int encode(Buffer buffer, int index, ComponentStack stack) {
        PatchEntries patch = stack.entries();
        boolean sameRelease = stack.protocolComponents().sameRelease(components);
        int at = VAR_INT.encode(buffer, index, patch.addedCount());
        at = VAR_INT.encode(buffer, at, patch.removedCount());
        at = encodeAdded(buffer, at, stack);
        for (PatchEntry entry : patch.entries()) {
            if (entry instanceof Removal removal) {
                at = VAR_INT.encode(
                        buffer, at, sameRelease ? removal.id() : target(removal).id());
            }
        }
        return at;
    }

    public int encodeAdded(Buffer buffer, int index, ComponentStack stack) {
        boolean sameValues = stack.protocolComponents().sameValues(components);
        int at = index;
        for (PatchEntry entry : stack.entries().entries()) {
            if (entry instanceof AddedEntry added) {
                ResolvedComponent<?> target = sameValues ? added.component() : target(added.component());
                at = VAR_INT.encode(buffer, at, target.id());
                at = delimited
                        ? encodeDelimited(buffer, at, added, target, sameValues)
                        : encodeValue(buffer, at, added, target, sameValues);
            }
        }
        return at;
    }

    private ResolvedComponent<?> target(Removal removal) {
        ResolvedComponent<?> component = removal.component();
        if (component == null) {
            throw new IllegalArgumentException("Cannot write a removed component without a name in another release");
        }
        return target(component);
    }

    private ResolvedComponent<?> target(ResolvedComponent<?> component) {
        ResolvedComponent<?> target = components.of(component.type());
        if (target == null) {
            throw new IllegalArgumentException("Unknown component " + component.type() + " in this release");
        }
        return target;
    }

    private static int encodeDelimited(
            Buffer buffer, int index, AddedEntry entry, ResolvedComponent<?> target, boolean sameValues) {
        Buffer value = new Buffer();
        int length = encodeValue(value, 0, entry, target, sameValues);
        int at = VAR_INT.encode(buffer, index, length);
        buffer.putBytes(at, value, 0, length);
        return at + length;
    }

    private static int encodeValue(
            Buffer buffer, int index, AddedEntry entry, ResolvedComponent<?> target, boolean sameValues) {
        if (sameValues && entry instanceof EncodedValue encoded) {
            return encoded.write(buffer, index);
        }
        return encode(target, buffer, index, entry.value());
    }

    @SuppressWarnings("unchecked")
    private static <T> int encode(ResolvedComponent<T> component, Buffer buffer, int index, Object value) {
        return component.codec().encode(buffer, index, (T) value);
    }
}
