/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.flag;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public final class FlagPartsFieldCodec implements FieldCodec {
    private final NumberCodec flags;
    private final List<FlagPart<?>> parts;
    private final long fields;

    public FlagPartsFieldCodec(NumberCodec flags, List<FlagPart<?>> parts) {
        long fields = 0;
        for (FlagPart<?> part : parts) {
            fields |= part.field().bit();
        }

        this.flags = flags;
        this.parts = List.copyOf(parts);
        this.fields = fields;
    }

    @Override
    public long fields() {
        return fields;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = flags.skip(buffer, index, end);
        if (next < 0) {
            return -1;
        }
        long sent = flags.decode(buffer, index);
        for (int part = 0; part < parts.size() && next >= 0; part++) {
            if ((sent & parts.get(part).bit()) != 0) {
                next = parts.get(part).codec().skip(buffer, next, end);
            }
        }
        return next;
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        long sent = flags.decode(buffer, index);
        int at = flags.skip(buffer, index, buffer.length());
        for (FlagPart<?> part : parts) {
            if ((sent & part.bit()) != 0) {
                values.storeObject(part.field().index(), part.codec().decode(buffer, at));
                at = part.codec().skip(buffer, at, buffer.length());
            } else {
                values.storeObject(part.field().index(), null);
            }
        }
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        long sent = 0;
        for (FlagPart<?> part : parts) {
            if (values.hasSentNumber(part.field().index()) || values.nullableAt(part.field()) != null) {
                sent |= part.bit();
            }
        }
        int at = flags.encode(buffer, index, sent);
        for (FlagPart<?> part : parts) {
            if ((sent & part.bit()) != 0) {
                at = encodePart(part, buffer, at, values);
            }
        }
        return at;
    }

    @Override
    public @Nullable NumberedCodec<?> numbered(int field) {
        for (FlagPart<?> part : parts) {
            if (part.field().index() == field) {
                return part.codec().numbered();
            }
        }
        return null;
    }

    @Override
    public int numberIndex(int field, Buffer buffer, int index) {
        long sent = flags.decode(buffer, index);
        int at = flags.skip(buffer, index, buffer.length());
        for (FlagPart<?> part : parts) {
            if ((sent & part.bit()) != 0) {
                if (part.field().index() == field) {
                    return at;
                }
                at = part.codec().skip(buffer, at, buffer.length());
            }
        }
        return -1;
    }

    private static <T> int encodePart(FlagPart<T> part, Buffer buffer, int index, FieldValues values) {
        int field = part.field().index();
        if (values.hasSentNumber(field)) {
            return Objects.requireNonNull(part.codec().numbered()).encodeNumber(buffer, index, values.number(field));
        }
        T value = values.nullableAt(part.field());
        if (value == null) {
            throw new IllegalStateException("Field " + field + " was never set");
        }
        return part.codec().encode(buffer, index, value);
    }
}
