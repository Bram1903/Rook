/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.action;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.field.Field;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.codec.sent.CoordinateFieldCodec;
import ac.rook.protocol.codec.sent.NullableCoordinateCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.geometry.direction.Axis;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public final class ActionFieldCodec<A> implements CoordinateFieldCodec {
    private final Field action;
    private final NullableCodec<A> actionCodec;
    private final List<ActionPart<A, ?>> parts;
    private final long fields;

    public ActionFieldCodec(Field action, NullableCodec<A> actionCodec, List<ActionPart<A, ?>> parts) {
        long fields = action.bit();
        for (ActionPart<A, ?> part : parts) {
            fields |= part.field().bit();
        }

        this.action = action;
        this.actionCodec = actionCodec;
        this.parts = List.copyOf(parts);
        this.fields = fields;
    }

    public ActionFieldCodec(Field action, Codec<A> actionCodec, List<ActionPart<A, ?>> parts) {
        this(action, new RequiredCodec<>(actionCodec), parts);
    }

    @Override
    public long fields() {
        return fields;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = actionCodec.skip(buffer, index, end);
        if (next < 0) {
            return -1;
        }
        A sent = actionCodec.decode(buffer, index);
        for (int part = 0; part < parts.size() && next >= 0; part++) {
            if (parts.get(part).appliesTo(sent)) {
                next = parts.get(part).codec().skip(buffer, next, end);
            }
        }
        return next;
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        A sent = actionCodec.decode(buffer, index);
        values.storeObject(action.index(), sent);
        int at = actionCodec.skip(buffer, index, buffer.length());
        for (ActionPart<A, ?> part : parts) {
            if (part.appliesTo(sent)) {
                values.storeDecoded(
                        part.field().index(),
                        part.codec().decode(buffer, at),
                        part.codec().numbered(),
                        buffer,
                        at);
                at = part.codec().skip(buffer, at, buffer.length());
            } else {
                values.storeObject(part.field().index(), null);
            }
        }
    }

    @Override
    public void decodeField(int field, Buffer buffer, int index, int end, StoredValues values) {
        if (field == action.index()) {
            values.storeObject(field, actionCodec.decode(buffer, index));
            return;
        }
        NullableCodec<?> codec = codecOf(field);
        int at = numberIndex(field, buffer, index);
        if (codec == null || at < 0) {
            values.storeObject(field, null);
        } else {
            values.storeDecoded(field, codec.decode(buffer, at), codec.numbered(), buffer, at);
        }
    }

    public @Nullable NullableCodec<?> codecOf(int field) {
        for (ActionPart<A, ?> part : parts) {
            if (part.field().index() == field) {
                return part.codec();
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public int encode(Buffer buffer, int index, FieldValues values) {
        A sent;
        int at;
        if (values.hasSentNumber(action.index())) {
            NumberedCodec<A> numbered = Objects.requireNonNull(actionCodec.numbered());
            long number = values.number(action.index());
            sent = numbered.valueOf(number);
            at = numbered.encodeNumber(buffer, index, number);
        } else {
            sent = (A) values.object(action.index());
            at = actionCodec.encode(buffer, index, sent);
        }
        for (ActionPart<A, ?> part : parts) {
            if (part.appliesTo(sent)) {
                at = encodePart(part, buffer, at, values, sent);
            }
        }
        return at;
    }

    @Override
    public @Nullable NumberedCodec<?> numbered(int field) {
        if (field == action.index()) {
            return actionCodec.numbered();
        }
        NullableCodec<?> codec = codecOf(field);
        return codec == null ? null : codec.numbered();
    }

    @Override
    public int numberIndex(int field, Buffer buffer, int index) {
        if (field == action.index()) {
            return index;
        }
        A sent = actionCodec.decode(buffer, index);
        int at = actionCodec.skip(buffer, index, buffer.length());
        for (ActionPart<A, ?> part : parts) {
            if (part.appliesTo(sent)) {
                if (part.field().index() == field) {
                    return at;
                }
                at = part.codec().skip(buffer, at, buffer.length());
            }
        }
        return -1;
    }

    @Override
    public boolean readsCoordinates(int field) {
        return coordinates(field) != null;
    }

    @Override
    public boolean present(int field, Buffer buffer, int index) {
        int at = numberIndex(field, buffer, index);
        return at >= 0 && Objects.requireNonNull(coordinates(field)).present(buffer, at);
    }

    @Override
    public double coordinate(int field, Buffer buffer, int index, Axis axis) {
        int at = numberIndex(field, buffer, index);
        return at < 0 ? 0.0 : Objects.requireNonNull(coordinates(field)).coordinate(buffer, at, axis);
    }

    private @Nullable NullableCoordinateCodec<?> coordinates(int field) {
        return codecOf(field) instanceof NullableCoordinateCodec<?> coordinates && coordinates.readsCoordinates()
                ? coordinates
                : null;
    }

    private static <A, T> int encodePart(
            ActionPart<A, T> part, Buffer buffer, int index, FieldValues values, @Nullable A sent) {
        int field = part.field().index();
        T value = values.nullableAt(part.field());
        if (values.hasSentNumber(field)) {
            return Objects.requireNonNull(part.codec().numbered()).encodeNumber(buffer, index, values.number(field));
        }
        if (value == null && part.required()) {
            throw new IllegalStateException("Field " + field + " of " + sent + " was never set");
        }
        return part.codec().encode(buffer, index, value);
    }
}
