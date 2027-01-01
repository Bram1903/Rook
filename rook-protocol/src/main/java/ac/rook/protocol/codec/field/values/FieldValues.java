/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.values;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.DoubleField;
import ac.rook.protocol.codec.field.Field;
import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.number.NumberKind;
import ac.rook.protocol.codec.sent.CoordinateFieldCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import ac.rook.protocol.codec.sent.SentItems;
import ac.rook.protocol.codec.sent.ValueCoordinates;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.packet.codec.PacketLayout;
import ac.rook.protocol.packet.type.PacketType;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class FieldValues extends PacketBytes {

    private static final int NONE_MISSING = -1;
    private static final ValueCoordinates VALUE_COORDINATES = new ValueCoordinates();

    private final PacketType<?> type;
    private final boolean created;
    private final @Nullable ListenerAccess access;
    private final StoredValues stored;

    private int reads;
    private int missing = NONE_MISSING;

    public FieldValues(PacketType<?> type, PacketLayout layout) {
        this(type, layout, false, null);
    }

    private FieldValues(PacketType<?> type, PacketLayout layout, boolean created, @Nullable ListenerAccess access) {
        super(layout);
        this.type = type;
        this.created = created;
        this.access = access;
        this.stored = new StoredValues(layout.fieldCount());
    }

    public static FieldValues created(PacketType<?> type, PacketLayout layout) {
        return new FieldValues(type, layout, true, null);
    }

    public static FieldValues passing(PacketType<?> type, PacketLayout layout) {
        return new FieldValues(type, layout, false, new ListenerAccess());
    }

    public boolean passing() {
        return access != null;
    }

    public boolean created() {
        return created;
    }

    public PacketType<?> type() {
        return type;
    }

    public PacketLayout layout() {
        return layout;
    }

    public void open(boolean changeable) {
        if (access != null) {
            access.open(changeable);
        }
    }

    // what was decoded is let go, so a connection has no packet in memory after it handled it
    public void close() {
        stored.clear();
        if (access != null) {
            access.close();
        }
    }

    public void read(Buffer buffer, int start, int end) {
        stored.clear();
        missing = NONE_MISSING;
        reads++;
        point(buffer, start, end);
    }

    public int reads() {
        return reads;
    }

    public int missing() {
        return missing;
    }

    public boolean changed() {
        return stored.changed();
    }

    public int changes() {
        return stored.changes();
    }

    public boolean has(Field field) {
        checkRead();
        return layout.has(field);
    }

    public boolean accepts(Field field) {
        return created || has(field);
    }

    public @Nullable FieldCodec fieldCodec(Field field) {
        checkRead();
        return layout.of(field);
    }

    public int intAt(IntField field) {
        return (int) number(field.index());
    }

    public long longAt(LongField field) {
        return number(field.index());
    }

    public float floatAt(FloatField field) {
        return Float.intBitsToFloat((int) number(field.index()));
    }

    public double doubleAt(DoubleField field) {
        return Double.longBitsToDouble(number(field.index()));
    }

    public boolean booleanAt(BooleanField field) {
        return number(field.index()) != 0;
    }

    @SuppressWarnings("unchecked")
    public <T> T objectAt(ObjectField<T> field) {
        return (T) object(field.index());
    }

    @SuppressWarnings("unchecked")
    public <T> @Nullable T nullableAt(NullableField<T> field) {
        return (T) objectOrNull(field.index());
    }

    public void set(IntField field, int value) {
        setNumber(field, value);
    }

    public void set(LongField field, long value) {
        setNumber(field, value);
    }

    public void set(FloatField field, float value) {
        setNumber(field, Float.floatToRawIntBits(value));
    }

    public void set(DoubleField field, double value) {
        setNumber(field, Double.doubleToRawLongBits(value));
    }

    public void set(BooleanField field, boolean value) {
        setNumber(field, value ? 1 : 0);
    }

    public <T> void set(ObjectField<T> field, T value) {
        setObject(field, Objects.requireNonNull(value));
    }

    public <T> void set(NullableField<T> field, @Nullable T value) {
        setObject(field, value);
    }

    private void setNumber(Field field, long value) {
        checkChange();
        if (created || layout.has(field)) {
            stored.setNumber(field.index(), value);
        }
    }

    private void setObject(Field field, @Nullable Object value) {
        checkChange();
        if (created || layout.has(field)) {
            stored.setObject(field.index(), value);
        }
    }

    // a number of a known kind is read from its bytes each time, which costs no more than storing it
    public long number(int field) {
        checkRead();
        if (!stored.has(field) && present()) {
            int position = layout.fieldCodecOf(field);
            NumberKind kind = position < 0 ? null : layout.kind(position);
            if (kind != null) {
                return kind.decode(buffer(), start(position));
            }
            decode(position, field);
        }
        return stored.has(field) ? stored.number(field) : 0;
    }

    public Object object(int field) {
        Object value = objectOrNull(field);
        if (value == null) {
            throw absent(field);
        }
        return value;
    }

    private IllegalStateException absent(int field) {
        if (stored.isSentNumber(field)) {
            return new IllegalStateException(
                    "Unknown value " + stored.number(field) + " in field " + field + " of " + type);
        }
        missing = field;
        return new IllegalStateException("Field " + field + " of " + type + " was never set");
    }

    public @Nullable Object objectOrNull(int field) {
        checkRead();
        if (stored.isSentNumber(field)) {
            return valueOfNumber(field);
        }
        if (!stored.has(field) && present()) {
            decode(layout.fieldCodecOf(field), field);
        }
        return stored.has(field) ? stored.object(field) : null;
    }

    private void decode(int position, int field) {
        if (position >= 0) {
            layout.fieldCodec(position).decodeField(field, buffer(), start(position), end(position), stored);
        }
    }

    public void storeDerived(Field field, @Nullable Object value) {
        checkRead();
        if (layout.has(field)) {
            stored.replaceObject(field.index(), value);
        }
    }

    public double coordinateAt(Field field, Axis axis) {
        checkRead();
        int position = sentCoordinates(field);
        if (position >= 0) {
            CoordinateFieldCodec coordinates = (CoordinateFieldCodec) layout.fieldCodec(position);
            return coordinates.coordinate(field.index(), buffer(), start(position), axis);
        }
        int index = field.index();
        return VALUE_COORDINATES.of(field instanceof NullableField<?> ? objectOrNull(index) : object(index), axis);
    }

    public int blockCoordinateAt(Field field, Axis axis) {
        return (int) coordinateAt(field, axis);
    }

    public boolean presentAt(NullableField<?> field) {
        checkRead();
        int position = sentCoordinates(field);
        if (position >= 0) {
            CoordinateFieldCodec coordinates = (CoordinateFieldCodec) layout.fieldCodec(position);
            return coordinates.present(field.index(), buffer(), start(position));
        }
        return objectOrNull(field.index()) != null;
    }

    private int sentCoordinates(Field field) {
        if (stored.has(field.index()) || !present()) {
            return -1;
        }
        int position = layout.fieldCodecOf(field.index());
        return position >= 0
                        && layout.fieldCodec(position) instanceof CoordinateFieldCodec coordinates
                        && coordinates.readsCoordinates(field.index())
                ? position
                : -1;
    }

    public boolean unchanged() {
        checkRead();
        return !stored.changed() && present();
    }

    public boolean sent(Field field) {
        checkRead();
        return present() && !stored.isSet(field.index()) && layout.has(field);
    }

    public Buffer sentBuffer() {
        checkRead();
        return buffer();
    }

    public int within(int index, int size) {
        if (index < 0 || size > end() - index) {
            throw new IllegalStateException("Packet " + type + " ends inside a field");
        }
        return index;
    }

    public int sentStart(Field field) {
        checkRead();
        return start(layout.fieldCodecOf(field.index()));
    }

    public int sentEnd(Field field) {
        checkRead();
        return end(layout.fieldCodecOf(field.index()));
    }

    public int sentItemStart(Field field, int item, SentItems items) {
        checkRead();
        return itemStart(layout.fieldCodecOf(field.index()), item, items);
    }

    public boolean hasSentNumber(int field) {
        checkRead();
        return stored.isSentNumber(field);
    }

    public int sentNumberAt(Field field) {
        long number = sentNumber(field, 0);
        if (number == NumberedCodec.NO_NUMBER) {
            throw new IllegalStateException("No number in field " + field.index() + " of " + type);
        }
        return (int) number;
    }

    public @Nullable Integer sentNumberOrNull(Field field) {
        long number = sentNumber(field, NumberedCodec.NO_NUMBER);
        return number == NumberedCodec.NO_NUMBER ? null : (int) number;
    }

    private long sentNumber(Field field, long notSent) {
        checkRead();
        int index = field.index();
        if (stored.isSentNumber(index)) {
            return stored.number(index);
        }
        int position = layout.fieldCodecOf(index);
        if (position < 0) {
            return notSent;
        }
        FieldCodec fieldCodec = layout.fieldCodec(position);
        NumberedCodec<?> numbered = fieldCodec.numbered(index);
        if (numbered == null) {
            return NumberedCodec.NO_NUMBER;
        }
        if (!stored.isSet(index) && present()) {
            int at = fieldCodec.numberIndex(index, buffer(), start(position));
            return at < 0 ? NumberedCodec.NO_NUMBER : numbered.number(buffer(), at);
        }
        return numberOf(numbered, objectOrNull(index));
    }

    public void setSentNumber(Field field, long number) {
        checkChange();
        if (!created) {
            FieldCodec fieldCodec = layout.of(field);
            if (fieldCodec == null) {
                return;
            }
            requireNumbered(fieldCodec, field.index());
        }
        stored.setSentNumber(field.index(), number);
    }

    private void requireNumbered(FieldCodec fieldCodec, int field) {
        if (fieldCodec.numbered(field) == null) {
            throw new IllegalArgumentException("Field " + field + " of " + type + " is not a number in this release");
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> long numberOf(NumberedCodec<T> numbered, @Nullable Object value) {
        return numbered.numberOf((T) value);
    }

    private @Nullable Object valueOfNumber(int field) {
        FieldCodec fieldCodec = layout.fieldCodec(layout.fieldCodecOf(field));
        return Objects.requireNonNull(fieldCodec.numbered(field)).valueOf(stored.number(field));
    }

    public int encode(Buffer out, int index) {
        return encode(out, index, stored.set(), this);
    }

    public void writeInto(FieldValues target) {
        decodeAll(stored);
        for (int field = 0; field < Long.SIZE; field++) {
            int position = target.layout.fieldCodecOf(field);
            boolean sentNumber = stored.isSentNumber(field);
            if (!stored.has(field) || (position < 0 && (sentNumber || !target.created))) {
                continue;
            }
            if (sentNumber) {
                target.requireNumbered(target.layout.fieldCodec(position), field);
            }
            stored.copyTo(target.stored, field);
        }
    }

    private void checkRead() {
        assert access == null || access.readable() : type + " read outside of its listener";
    }

    private void checkChange() {
        assert access == null || access.changeable() : type + " changed outside of a listener that may";
    }
}
