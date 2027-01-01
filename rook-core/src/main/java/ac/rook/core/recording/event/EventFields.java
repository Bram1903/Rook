/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.event;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;

public record EventFields(SequencedMap<String, Value> values) {

    public record Value(FieldType type, Object value) {}

    public static <E> EventFields of(EventType<E> type, E event) {
        SequencedMap<String, Value> values = new LinkedHashMap<>();
        for (Field<E> field : type.fields()) {
            values.put(field.name(), new Value(field.type(), type.value(field.name(), event)));
        }
        return new EventFields(values);
    }

    public boolean has(String field) {
        return values.containsKey(field);
    }

    public long number(String field) {
        return (long) value(field, FieldType.NUMBER);
    }

    public long time(String field) {
        return (long) value(field, FieldType.TIME);
    }

    public double decimal(String field) {
        return (double) value(field, FieldType.DECIMAL);
    }

    public boolean bool(String field) {
        return (boolean) value(field, FieldType.BOOL);
    }

    public String text(String field) {
        return (String) value(field, FieldType.TEXT);
    }

    @SuppressWarnings("unchecked")
    public SequencedMap<String, String> entries(String field) {
        return (SequencedMap<String, String>) value(field, FieldType.ENTRIES);
    }

    public EventFields withText(String field, String text) {
        return with(field, FieldType.TEXT, text);
    }

    public EventFields withoutEntries(String field) {
        return with(field, FieldType.ENTRIES, new LinkedHashMap<String, String>());
    }

    public long characters() {
        long characters = 0;
        for (Value value : values.values()) {
            characters += switch (value.value()) {
                case String text -> text.length();
                case Map<?, ?> entries -> characters(entries);
                default -> 0;
            };
        }
        return characters;
    }

    public EventType<EventFields> type(String event) {
        List<Field<EventFields>> fields = new ArrayList<>(values.size());
        values.forEach((name, value) -> fields.add(field(name, value.type())));
        return EventType.of(event, fields);
    }

    private static Field<EventFields> field(String name, FieldType type) {
        return switch (type) {
            case NUMBER -> Field.number(name, fields -> fields.number(name));
            case TIME -> Field.time(name, fields -> fields.time(name));
            case DECIMAL -> Field.decimal(name, fields -> fields.decimal(name));
            case BOOL -> Field.bool(name, fields -> fields.bool(name));
            case TEXT -> Field.text(name, fields -> fields.text(name));
            case ENTRIES -> Field.entries(name, fields -> fields.entries(name));
        };
    }

    private static long characters(Map<?, ?> entries) {
        long characters = 0;
        for (Map.Entry<?, ?> entry : entries.entrySet()) {
            characters += entry.getKey().toString().length()
                    + entry.getValue().toString().length();
        }
        return characters;
    }

    private EventFields with(String field, FieldType type, Object value) {
        SequencedMap<String, Value> changed = new LinkedHashMap<>(values);
        changed.put(field, new Value(type, value));
        return new EventFields(changed);
    }

    private Object value(String field, FieldType type) {
        Value value = values.get(field);
        if (value == null || value.type() != type) {
            throw new IllegalArgumentException("No " + type + " named " + field + " in " + values.keySet());
        }
        return value.value();
    }
}
