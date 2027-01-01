/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.event;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.schema.FieldSchema;
import ac.rook.core.recording.file.schema.Schema;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

// what a recording holds of one kind of event, declared once as a constant. A field is found by its name, so a new one
// can be added at any time, and a field whose meaning changes gets another name
@Getter
public final class EventType<E> {

    private final String name;
    private final List<Field<E>> fields;
    private final byte[] description;

    private EventType(String name, List<Field<E>> fields) {
        this.name = name;
        this.fields = fields;
        this.description = description(name, fields);
    }

    @SafeVarargs
    @SuppressWarnings("varargs")
    public static <E> EventType<E> of(String name, Field<E>... fields) {
        return new EventType<>(name, List.of(fields));
    }

    public static <E> EventType<E> of(String name, List<Field<E>> fields) {
        return new EventType<>(name, List.copyOf(fields));
    }

    public Object value(String fieldName, E event) {
        for (Field<E> field : fields) {
            if (field.name().equals(fieldName)) {
                return value(field, event);
            }
        }
        throw new IllegalArgumentException("No field " + fieldName + " in " + name);
    }

    public String describe(E event) {
        StringJoiner words = new StringJoiner(", ", name + ": ", "").setEmptyValue(name);
        for (Field<E> field : fields) {
            words.add(field.name() + " " + value(field, event));
        }
        return words.toString();
    }

    private static <E> Object value(Field<E> field, E event) {
        return switch (field) {
            case Field.Number<E> number -> number.value().applyAsLong(event);
            case Field.Time<E> time -> time.value().applyAsLong(event);
            case Field.Decimal<E> decimal -> decimal.value().applyAsDouble(event);
            case Field.Bool<E> bool -> bool.value().test(event);
            case Field.Text<E> text -> text.value().apply(event);
            case Field.Entries<E> entries -> entries.value().apply(event);
        };
    }

    private static <E> byte[] description(String name, List<Field<E>> fields) {
        List<FieldSchema> schemas = new ArrayList<>(fields.size());
        fields.forEach(
                field -> schemas.add(new FieldSchema(field.name(), field.type().id())));
        ByteWriter out = new ByteWriter();
        new Schema.Event(name, schemas).write(out);
        return out.toArray();
    }
}
