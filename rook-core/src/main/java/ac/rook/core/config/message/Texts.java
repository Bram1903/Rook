/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message;

import ac.rook.core.config.section.ConfigSection;

import java.lang.reflect.RecordComponent;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class Texts {

    private Texts() {}

    @SuppressWarnings("unchecked")
    public static <T extends Record> T read(T defaults, ConfigSection section) {
        RecordComponent[] fields = defaults.getClass().getRecordComponents();
        Class<?>[] types = new Class<?>[fields.length];
        Object[] values = new Object[fields.length];
        try {
            for (int index = 0; index < fields.length; index++) {
                types[index] = fields[index].getType();
                Object value = fields[index].getAccessor().invoke(defaults);
                values[index] = read(value, section, key(fields[index].getName()));
            }
            return (T) defaults.getClass().getDeclaredConstructor(types).newInstance(values);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Cannot read a " + defaults.getClass().getName(), exception);
        }
    }

    private static Object read(Object value, ConfigSection section, String key) {
        return switch (value) {
            case Message message -> message.read(section, key);
            case Record text -> read(text, section.section(key));
            case Map<?, ?> byConstant -> readAll(byConstant, section.section(key));
            default -> throw new IllegalArgumentException("Not a text: " + value);
        };
    }

    private static String key(String field) {
        return field.replaceAll("([A-Z])", "-$1").toLowerCase(Locale.ROOT);
    }

    private static Map<Object, Object> readAll(Map<?, ?> byConstant, ConfigSection section) {
        Map<Object, Object> read = new LinkedHashMap<>();
        byConstant.forEach((constant, value) -> {
            String key = ((Enum<?>) constant).name().toLowerCase(Locale.ROOT).replace('_', '-');
            read.put(constant, read(value, section, key));
        });
        return Collections.unmodifiableMap(read);
    }
}
