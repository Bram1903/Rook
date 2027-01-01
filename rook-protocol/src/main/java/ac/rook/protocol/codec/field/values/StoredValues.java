/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.values;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class StoredValues {

    private static final long[] NO_NUMBERS = new long[0];
    private static final @Nullable Object[] NO_OBJECTS = new Object[0];

    private final int fields;

    private long[] numbers = NO_NUMBERS;
    private @Nullable Object[] objects = NO_OBJECTS;
    private long stored;
    private long set;
    private long sentNumbers;
    private int changes;

    StoredValues(int fields) {
        this.fields = fields;
    }

    public void storeNumber(int field, long value) {
        if (!has(field)) {
            numbersFor(field)[field] = value;
            stored |= 1L << field;
        }
    }

    public void storeObject(int field, @Nullable Object value) {
        if (!has(field)) {
            objectsFor(field)[field] = value;
            stored |= 1L << field;
        }
    }

    // a number that names no value is stored, so it is written back as it came
    public void storeDecoded(
            int field, @Nullable Object value, @Nullable NumberedCodec<?> numbered, Buffer buffer, int index) {
        long number = value == null && numbered != null ? numbered.number(buffer, index) : NumberedCodec.NO_NUMBER;
        if (number == NumberedCodec.NO_NUMBER) {
            storeObject(field, value);
        } else if (!has(field)) {
            storeSentNumber(field, number);
        }
    }

    boolean has(int field) {
        return (stored & (1L << field)) != 0;
    }

    boolean isSentNumber(int field) {
        return (sentNumbers & (1L << field)) != 0;
    }

    boolean isSet(int field) {
        return (set & (1L << field)) != 0;
    }

    boolean changed() {
        return set != 0;
    }

    long set() {
        return set;
    }

    int changes() {
        return changes;
    }

    long number(int field) {
        return field < numbers.length ? numbers[field] : 0;
    }

    @Nullable
    Object object(int field) {
        return field < objects.length ? objects[field] : null;
    }

    void replaceObject(int field, @Nullable Object value) {
        objectsFor(field)[field] = value;
        stored |= 1L << field;
    }

    void setNumber(int field, long value) {
        numbersFor(field)[field] = value;
        change(field);
    }

    void setObject(int field, @Nullable Object value) {
        objectsFor(field)[field] = value;
        sentNumbers &= ~(1L << field);
        change(field);
    }

    void setSentNumber(int field, long number) {
        storeSentNumber(field, number);
        change(field);
    }

    void copyTo(StoredValues target, int field) {
        if (isSentNumber(field)) {
            target.setSentNumber(field, numbers[field]);
            return;
        }
        if (field < numbers.length) {
            target.numbersFor(field)[field] = numbers[field];
        }
        target.setObject(field, object(field));
    }

    void clear() {
        if (stored != 0) {
            Arrays.fill(objects, null);
        }
        stored = 0;
        set = 0;
        sentNumbers = 0;
    }

    private void change(int field) {
        stored |= 1L << field;
        set |= 1L << field;
        changes++;
    }

    private void storeSentNumber(int field, long number) {
        numbersFor(field)[field] = number;
        if (field < objects.length) {
            objects[field] = null;
        }
        stored |= 1L << field;
        sentNumbers |= 1L << field;
    }

    private long[] numbersFor(int field) {
        if (field >= numbers.length) {
            numbers = Arrays.copyOf(numbers, Math.max(fields, field + 1));
        }
        return numbers;
    }

    private @Nullable Object[] objectsFor(int field) {
        if (field >= objects.length) {
            objects = Arrays.copyOf(objects, Math.max(fields, field + 1));
        }
        return objects;
    }
}
