/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.event;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.schema.FieldSchema;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;

// the values of an event in the order of its type, a time as nanoseconds since the event
public final class EventCodec {

    private EventCodec() {}

    public static <E> int size(EventType<E> type, E event, long nanos) {
        List<Field<E>> fields = type.fields();
        int size = 0;
        for (int index = 0; index < fields.size(); index++) {
            size += size(fields.get(index), event, nanos);
        }
        return size;
    }

    public static <E> void write(EventType<E> type, E event, long nanos, ByteWriter out) {
        List<Field<E>> fields = type.fields();
        for (int index = 0; index < fields.size(); index++) {
            write(fields.get(index), event, nanos, out);
        }
    }

    // stops at a field type this build does not know, as nothing says where that field ends
    public static EventFields read(List<FieldSchema> fields, long nanos, ByteReader in) {
        SequencedMap<String, EventFields.Value> values = new LinkedHashMap<>();
        for (FieldSchema field : fields) {
            FieldType type = FieldType.of(field.type());
            if (type == null) {
                break;
            }
            values.put(field.name(), new EventFields.Value(type, value(type, nanos, in)));
        }
        return new EventFields(values);
    }

    private static <E> int size(Field<E> field, E event, long nanos) {
        return switch (field) {
            case Field.Number<E> number -> ByteWriter.signedSize(number.value().applyAsLong(event));
            case Field.Time<E> time -> ByteWriter.signedSize(time.value().applyAsLong(event) - nanos);
            case Field.Decimal<E> _ -> Double.BYTES;
            case Field.Bool<E> _ -> 1;
            case Field.Text<E> text -> ByteWriter.textSize(text.value().apply(event));
            case Field.Entries<E> entries -> size(entries.value().apply(event));
        };
    }

    private static int size(Map<String, String> entries) {
        int size = ByteWriter.varLongSize(entries.size());
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            size += ByteWriter.textSize(entry.getKey()) + ByteWriter.textSize(entry.getValue());
        }
        return size;
    }

    private static <E> void write(Field<E> field, E event, long nanos, ByteWriter out) {
        switch (field) {
            case Field.Number<E> number -> out.signed(number.value().applyAsLong(event));
            case Field.Time<E> time -> out.signed(time.value().applyAsLong(event) - nanos);
            case Field.Decimal<E> decimal -> out.decimal(decimal.value().applyAsDouble(event));
            case Field.Bool<E> bool -> out.unsignedByte(bool.value().test(event) ? 1 : 0);
            case Field.Text<E> text -> out.text(text.value().apply(event));
            case Field.Entries<E> entries -> out.entries(entries.value().apply(event));
        }
    }

    private static Object value(FieldType type, long nanos, ByteReader in) {
        return switch (type) {
            case NUMBER -> in.signed();
            case TIME -> nanos + in.signed();
            case DECIMAL -> in.decimal();
            case BOOL -> in.unsignedByte() != 0;
            case TEXT -> in.text();
            case ENTRIES -> in.entries();
        };
    }
}
